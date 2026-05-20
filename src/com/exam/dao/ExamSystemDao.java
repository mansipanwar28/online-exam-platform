package com.exam.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.exam.model.Exam;
import com.exam.model.Organization;
import com.exam.model.Question;
import com.exam.model.Submission;
import com.exam.model.User;
import com.exam.util.DBConnection;
import com.exam.util.JsonUtil;
import com.exam.util.PasswordUtil;

public class ExamSystemDao {
    public void ensureDemoData() throws SQLException {
        try (Connection connection = DBConnection.getConnection()) {
            ensurePasswordColumnLength(connection);
            ensureSubmissionResultColumn(connection);
            long orgCount = count(connection, "SELECT COUNT(*) FROM organizations");
            if (orgCount > 0) {
                return;
            }

            connection.setAutoCommit(false);
            try {
                long orgId = insertOrganization(connection, "Demo Institute", "DEMO2025");
                long adminId = insertUser(connection, orgId, "Admin User", "admin@demo.com", "admin", "admin", "admin");
                long examinerId = insertUser(connection, orgId, "Dr. Smith", "examiner@demo.com", "examiner", "exam", "examiner");
                long studentId = insertUser(connection, orgId, "John Student", "student@demo.com", "student", "student", "student");

                String insertExamSql = """
                        INSERT INTO exams (org_id, created_by, title, description, time_limit_minutes, start_at, end_at)
                        VALUES (?, ?, ?, ?, ?, ?, ?)
                        """;
                long examId;
                try (PreparedStatement statement = connection.prepareStatement(insertExamSql, Statement.RETURN_GENERATED_KEYS)) {
                    statement.setLong(1, orgId);
                    statement.setLong(2, examinerId);
                    statement.setString(3, "JavaScript Basics");
                    statement.setString(4, "Test your JavaScript knowledge");
                    statement.setInt(5, 5);
                    statement.setTimestamp(6, Timestamp.from(Instant.now().minusSeconds(3600)));
                    statement.setTimestamp(7, Timestamp.from(Instant.now().plusSeconds(86400)));
                    statement.executeUpdate();
                    try (ResultSet keys = statement.getGeneratedKeys()) {
                        keys.next();
                        examId = keys.getLong(1);
                    }
                }

                insertQuestion(connection, examId, "What does JS stand for?",
                        new String[]{"Java Source", "Just Script", "JavaScript", "JScript"}, 2, 2, 1);
                insertQuestion(connection, examId, "Which symbol is used for comments in JavaScript?",
                        new String[]{"//", "<!--", "#", "**"}, 0, 2, 2);

                try (PreparedStatement statement = connection.prepareStatement(
                        "INSERT INTO exam_assignments (exam_id, student_id) VALUES (?, ?)")) {
                    statement.setLong(1, examId);
                    statement.setLong(2, studentId);
                    statement.executeUpdate();
                }

                connection.commit();
            } catch (SQLException ex) {
                connection.rollback();
                throw ex;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    public String buildStateJson(User currentUser) throws SQLException {
        try (Connection connection = DBConnection.getConnection()) {
            String organizationJson = "null";
            String usersJson = "[]";
            String examsJson = "[]";
            String submissionsJson = "[]";

            if (currentUser != null) {
                Organization organization = getOrganizationById(connection, currentUser.getOrgId());
                organizationJson = organization == null ? "null" : organization.toJson();
                usersJson = JsonUtil.array(getUsersByOrg(connection, currentUser.getOrgId()), User::toJson);
                examsJson = JsonUtil.array(getExamsByOrg(connection, currentUser.getOrgId()), Exam::toJson);
                submissionsJson = JsonUtil.array(getSubmissionsByOrg(connection, currentUser.getOrgId()), Submission::toJson);
            }

            return "{"
                    + "\"success\":true,"
                    + "\"currentUser\":" + (currentUser == null ? "null" : currentUser.toJson()) + ","
                    + "\"organization\":" + organizationJson + ","
                    + "\"users\":" + usersJson + ","
                    + "\"exams\":" + examsJson + ","
                    + "\"submissions\":" + submissionsJson + ","
                    + "\"metrics\":{"
                    + "\"organizations\":" + count(connection, "SELECT COUNT(*) FROM organizations") + ","
                    + "\"users\":" + count(connection, "SELECT COUNT(*) FROM users") + ","
                    + "\"exams\":" + count(connection, "SELECT COUNT(*) FROM exams")
                    + "}"
                    + "}";
        }
    }

    public User authenticate(String username, String password) throws SQLException {
        String sql = "SELECT id, org_id, name, email, username, password, role FROM users WHERE username = ?";
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, username);
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    User user = mapUser(rs);
                    if (!PasswordUtil.verify(password, user.getPassword())) {
                        return null;
                    }
                    if (!PasswordUtil.isHashed(user.getPassword())) {
                        updatePasswordHash(connection, user.getId(), password);
                    }
                    user.setPassword(null);
                    return user;
                }
            }
        }
        return null;
    }

    public User register(String name, String email, String username, String password, String role, String inviteCode, String orgName)
            throws SQLException {
        try (Connection connection = DBConnection.getConnection()) {
            if (usernameExists(connection, username)) {
                throw new SQLException("Username already exists.");
            }

            connection.setAutoCommit(false);
            try {
                long orgId;
                if ("admin".equals(role)) {
                    orgId = insertOrganization(connection, orgName, generateInviteCode());
                } else {
                    Organization organization = getOrganizationByInviteCode(connection, inviteCode);
                    if (organization == null) {
                        throw new SQLException("Invalid organization invite code.");
                    }
                    orgId = organization.getId();
                }

                long userId = insertUser(connection, orgId, name, email, username, password, role);
                connection.commit();
                return getUserById(userId);
            } catch (SQLException ex) {
                connection.rollback();
                throw ex;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    public User addUser(long orgId, String name, String email, String username, String password, String role) throws SQLException {
        try (Connection connection = DBConnection.getConnection()) {
            if (usernameExists(connection, username)) {
                throw new SQLException("Username already exists.");
            }
            long id = insertUser(connection, orgId, name, email, username, password, role);
            return getUserById(id);
        }
    }

    public void deleteUser(long orgId, long userId) throws SQLException {
        String sql = "DELETE FROM users WHERE id = ? AND org_id = ? AND role <> 'admin'";
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            statement.setLong(2, orgId);
            statement.executeUpdate();
        }
    }

    public void saveExam(long orgId, long currentUserId, String examId, String title, String description, int timeLimit,
                         String startAt, String endAt, String[] questionText, String[] optionA, String[] optionB,
                         String[] optionC, String[] optionD, String[] correctOptions, String[] marks,
                         String[] assignedStudentIds) throws SQLException {
        try (Connection connection = DBConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                long resolvedExamId;
                if (examId != null && !examId.isBlank()) {
                    resolvedExamId = Long.parseLong(examId);
                    updateExam(connection, orgId, currentUserId, resolvedExamId, title, description, timeLimit, startAt, endAt);
                    deleteExamQuestions(connection, resolvedExamId);
                    deleteAssignments(connection, resolvedExamId);
                } else {
                    resolvedExamId = insertExam(connection, orgId, currentUserId, title, description, timeLimit, startAt, endAt);
                }

                for (int i = 0; i < questionText.length; i++) {
                    insertQuestion(connection, resolvedExamId, questionText[i],
                            new String[]{optionA[i], optionB[i], optionC[i], optionD[i]},
                            Integer.parseInt(correctOptions[i]), Integer.parseInt(marks[i]), i + 1);
                }

                if (assignedStudentIds != null) {
                    try (PreparedStatement statement = connection.prepareStatement(
                            "INSERT INTO exam_assignments (exam_id, student_id) VALUES (?, ?)")) {
                        for (String studentId : assignedStudentIds) {
                            statement.setLong(1, resolvedExamId);
                            statement.setLong(2, Long.parseLong(studentId));
                            statement.addBatch();
                        }
                        statement.executeBatch();
                    }
                }

                connection.commit();
            } catch (SQLException ex) {
                connection.rollback();
                throw ex;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    public void deleteExam(long orgId, long currentUserId, long examId) throws SQLException {
        String sql = "DELETE FROM exams WHERE id = ? AND org_id = ? AND created_by = ?";
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, examId);
            statement.setLong(2, orgId);
            statement.setLong(3, currentUserId);
            statement.executeUpdate();
        }
    }

    public void updateAssignments(long orgId, long examId, String[] assignedStudentIds) throws SQLException {
        try (Connection connection = DBConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                deleteAssignments(connection, examId);
                if (assignedStudentIds != null) {
                    try (PreparedStatement statement = connection.prepareStatement(
                            "INSERT INTO exam_assignments (exam_id, student_id) VALUES (?, ?)")) {
                        for (String studentId : assignedStudentIds) {
                            statement.setLong(1, examId);
                            statement.setLong(2, Long.parseLong(studentId));
                            statement.addBatch();
                        }
                        statement.executeBatch();
                    }
                }
                connection.commit();
            } catch (SQLException ex) {
                connection.rollback();
                throw ex;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    public Submission submitExam(long studentId, long examId, String[] answers) throws SQLException {
        try (Connection connection = DBConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                ensureSubmissionResultColumn(connection);
                if (submissionExists(connection, studentId, examId)) {
                    throw new SQLException("Exam already submitted.");
                }

            Exam exam = getExamById(connection, examId);
            if (!exam.getAssignedStudentIds().contains(String.valueOf(studentId))) {
                throw new SQLException("You are not assigned to this exam.");
            }

            Instant now = Instant.now();
            Instant startAt = Instant.parse(exam.getStartAt());
            Instant endAt = Instant.parse(exam.getEndAt());
            if (now.isBefore(startAt)) {
                throw new SQLException("Exam has not opened yet.");
            }
            if (now.isAfter(endAt)) {
                throw new SQLException("Exam is already closed.");
            }

            int score = 0;
            int totalMarks = 0;
            StringBuilder detail = new StringBuilder();

            for (int i = 0; i < exam.getQuestions().size(); i++) {
                Question question = exam.getQuestions().get(i);
                totalMarks += question.getMarks();
                Integer selected = null;
                if (answers != null && i < answers.length && answers[i] != null && !answers[i].isBlank()) {
                    selected = Integer.parseInt(answers[i]);
                }
                boolean correct = selected != null && selected == question.getCorrectOption();
                if (correct) {
                    score += question.getMarks();
                }
                if (i > 0) {
                    detail.append("<br>");
                }
                detail.append("Q").append(i + 1).append(": ")
                        .append(correct ? "✓ Correct" : "✗ Wrong")
                        .append(" (")
                        .append(selected == null ? "Not answered" : String.valueOf((char) ('A' + selected)))
                        .append(")");
            }

            int percentage = totalMarks == 0 ? 0 : Math.round((score * 100f) / totalMarks);
            String resultStatus = percentage >= 40 ? "PASS" : "FAIL";
            String sql = """
                    INSERT INTO submissions (exam_id, student_id, score, total_marks, percentage, result_status, answers_detail, submitted_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                    """;

            try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                statement.setLong(1, examId);
                statement.setLong(2, studentId);
                statement.setInt(3, score);
                statement.setInt(4, totalMarks);
                statement.setInt(5, percentage);
                statement.setString(6, resultStatus);
                statement.setString(7, detail.toString());
                statement.setTimestamp(8, Timestamp.from(Instant.now()));
                statement.executeUpdate();
                try (ResultSet keys = statement.getGeneratedKeys()) {
                    keys.next();
                    Submission submission = getSubmissionById(connection, keys.getLong(1));
                    connection.commit();
                    return submission;
                }
            }
            } catch (SQLException ex) {
                connection.rollback();
                throw ex;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    public String buildExamResultsCsv(long orgId, long examId) throws SQLException {
        String sql = """
                SELECT u.name, s.score, s.total_marks, s.percentage, s.result_status
                FROM submissions s
                JOIN users u ON u.id = s.student_id
                JOIN exams e ON e.id = s.exam_id
                WHERE e.org_id = ? AND e.id = ?
                ORDER BY s.submitted_at DESC
                """;
        StringBuilder csv = new StringBuilder("Student,Score,Total,Percentage,Result\n");
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, orgId);
            statement.setLong(2, examId);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    csv.append(csvValue(rs.getString("name"))).append(',')
                            .append(rs.getInt("score")).append(',')
                            .append(rs.getInt("total_marks")).append(',')
                            .append(rs.getInt("percentage")).append(',')
                            .append(csvValue(rs.getString("result_status"))).append('\n');
                }
            }
        }
        return csv.toString();
    }

    public User getUserById(long userId) throws SQLException {
        try (Connection connection = DBConnection.getConnection()) {
            return getUserById(connection, userId);
        }
    }

    public Organization getOrganizationForUser(long orgId) throws SQLException {
        try (Connection connection = DBConnection.getConnection()) {
            return getOrganizationById(connection, orgId);
        }
    }

    private long insertOrganization(Connection connection, String name, String inviteCode) throws SQLException {
        String sql = "INSERT INTO organizations (name, invite_code) VALUES (?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, name);
            statement.setString(2, inviteCode);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        }
    }

    private long insertUser(Connection connection, long orgId, String name, String email, String username, String password, String role)
            throws SQLException {
        String sql = """
                INSERT INTO users (org_id, name, email, username, password, role)
                VALUES (?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setLong(1, orgId);
            statement.setString(2, name);
            statement.setString(3, email);
            statement.setString(4, username);
            statement.setString(5, PasswordUtil.hash(password));
            statement.setString(6, role);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        }
    }

    private void updatePasswordHash(Connection connection, long userId, String password) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("UPDATE users SET password = ? WHERE id = ?")) {
            statement.setString(1, PasswordUtil.hash(password));
            statement.setLong(2, userId);
            statement.executeUpdate();
        }
    }

    private long insertExam(Connection connection, long orgId, long createdBy, String title, String description, int timeLimit,
                            String startAt, String endAt) throws SQLException {
        String sql = """
                INSERT INTO exams (org_id, created_by, title, description, time_limit_minutes, start_at, end_at)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setLong(1, orgId);
            statement.setLong(2, createdBy);
            statement.setString(3, title);
            statement.setString(4, description);
            statement.setInt(5, timeLimit);
            statement.setTimestamp(6, Timestamp.valueOf(startAt.replace("T", " ") + ":00"));
            statement.setTimestamp(7, Timestamp.valueOf(endAt.replace("T", " ") + ":00"));
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        }
    }

    private void updateExam(Connection connection, long orgId, long createdBy, long examId, String title, String description,
                            int timeLimit, String startAt, String endAt) throws SQLException {
        String sql = """
                UPDATE exams
                SET title = ?, description = ?, time_limit_minutes = ?, start_at = ?, end_at = ?
                WHERE id = ? AND org_id = ? AND created_by = ?
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, title);
            statement.setString(2, description);
            statement.setInt(3, timeLimit);
            statement.setTimestamp(4, Timestamp.valueOf(startAt.replace("T", " ") + ":00"));
            statement.setTimestamp(5, Timestamp.valueOf(endAt.replace("T", " ") + ":00"));
            statement.setLong(6, examId);
            statement.setLong(7, orgId);
            statement.setLong(8, createdBy);
            statement.executeUpdate();
        }
    }

    private void insertQuestion(Connection connection, long examId, String questionText, String[] options, int correctOption, int marks,
                                int displayOrder) throws SQLException {
        String sql = """
                INSERT INTO exam_questions
                (exam_id, question_text, option_a, option_b, option_c, option_d, correct_option, marks, display_order)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, examId);
            statement.setString(2, questionText);
            statement.setString(3, options[0]);
            statement.setString(4, options[1]);
            statement.setString(5, options[2]);
            statement.setString(6, options[3]);
            statement.setInt(7, correctOption);
            statement.setInt(8, marks);
            statement.setInt(9, displayOrder);
            statement.executeUpdate();
        }
    }

    private void deleteExamQuestions(Connection connection, long examId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("DELETE FROM exam_questions WHERE exam_id = ?")) {
            statement.setLong(1, examId);
            statement.executeUpdate();
        }
    }

    private void deleteAssignments(Connection connection, long examId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("DELETE FROM exam_assignments WHERE exam_id = ?")) {
            statement.setLong(1, examId);
            statement.executeUpdate();
        }
    }

    private List<User> getUsersByOrg(Connection connection, long orgId) throws SQLException {
        String sql = "SELECT id, org_id, name, email, username, password, role FROM users WHERE org_id = ? ORDER BY role, name";
        List<User> users = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, orgId);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    users.add(mapUser(rs));
                }
            }
        }
        return users;
    }

    private List<Exam> getExamsByOrg(Connection connection, long orgId) throws SQLException {
        String sql = """
                SELECT id, org_id, created_by, title, description, time_limit_minutes, start_at, end_at
                FROM exams
                WHERE org_id = ?
                ORDER BY start_at DESC
                """;
        Map<Long, Exam> examMap = new LinkedHashMap<>();
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, orgId);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    Exam exam = new Exam();
                    exam.setId(rs.getLong("id"));
                    exam.setOrgId(rs.getLong("org_id"));
                    exam.setCreatedBy(rs.getLong("created_by"));
                    exam.setTitle(rs.getString("title"));
                    exam.setDescription(rs.getString("description"));
                    exam.setTimeLimit(rs.getInt("time_limit_minutes"));
                    exam.setStartAt(rs.getTimestamp("start_at").toInstant().toString());
                    exam.setEndAt(rs.getTimestamp("end_at").toInstant().toString());
                    examMap.put(exam.getId(), exam);
                }
            }
        }

        loadQuestions(connection, examMap);
        loadAssignments(connection, examMap);
        return new ArrayList<>(examMap.values());
    }

    private Exam getExamById(Connection connection, long examId) throws SQLException {
        String sql = """
                SELECT id, org_id, created_by, title, description, time_limit_minutes, start_at, end_at
                FROM exams
                WHERE id = ?
                """;
        Map<Long, Exam> examMap = new LinkedHashMap<>();
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, examId);
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    Exam exam = new Exam();
                    exam.setId(rs.getLong("id"));
                    exam.setOrgId(rs.getLong("org_id"));
                    exam.setCreatedBy(rs.getLong("created_by"));
                    exam.setTitle(rs.getString("title"));
                    exam.setDescription(rs.getString("description"));
                    exam.setTimeLimit(rs.getInt("time_limit_minutes"));
                    exam.setStartAt(rs.getTimestamp("start_at").toInstant().toString());
                    exam.setEndAt(rs.getTimestamp("end_at").toInstant().toString());
                    examMap.put(exam.getId(), exam);
                }
            }
        }
        loadQuestions(connection, examMap);
        loadAssignments(connection, examMap);
        return examMap.values().stream().findFirst().orElseThrow(() -> new SQLException("Exam not found."));
    }

    private void loadQuestions(Connection connection, Map<Long, Exam> examMap) throws SQLException {
        if (examMap.isEmpty()) {
            return;
        }
        String sql = """
                SELECT id, exam_id, question_text, option_a, option_b, option_c, option_d, correct_option, marks, display_order
                FROM exam_questions
                WHERE exam_id IN (%s)
                ORDER BY exam_id, display_order
                """.formatted(buildInClause(examMap.size()));
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            bindIds(statement, examMap.keySet());
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    Exam exam = examMap.get(rs.getLong("exam_id"));
                    if (exam == null) {
                        continue;
                    }
                    Question question = new Question();
                    question.setId(rs.getLong("id"));
                    question.setQuestionText(rs.getString("question_text"));
                    question.setOptions(new String[]{
                            rs.getString("option_a"),
                            rs.getString("option_b"),
                            rs.getString("option_c"),
                            rs.getString("option_d")
                    });
                    question.setCorrectOption(rs.getInt("correct_option"));
                    question.setMarks(rs.getInt("marks"));
                    question.setDisplayOrder(rs.getInt("display_order"));
                    exam.getQuestions().add(question);
                }
            }
        }
    }

    private void loadAssignments(Connection connection, Map<Long, Exam> examMap) throws SQLException {
        if (examMap.isEmpty()) {
            return;
        }
        String sql = """
                SELECT exam_id, student_id
                FROM exam_assignments
                WHERE exam_id IN (%s)
                ORDER BY exam_id
                """.formatted(buildInClause(examMap.size()));
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            bindIds(statement, examMap.keySet());
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    Exam exam = examMap.get(rs.getLong("exam_id"));
                    if (exam != null) {
                        exam.getAssignedStudentIds().add(String.valueOf(rs.getLong("student_id")));
                    }
                }
            }
        }
    }

    private List<Submission> getSubmissionsByOrg(Connection connection, long orgId) throws SQLException {
        String sql = """
                SELECT s.id, s.exam_id, s.student_id, s.score, s.total_marks, s.percentage, s.result_status, s.answers_detail, s.submitted_at
                FROM submissions s
                JOIN exams e ON e.id = s.exam_id
                WHERE e.org_id = ?
                ORDER BY s.submitted_at DESC
                """;
        List<Submission> submissions = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, orgId);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    submissions.add(mapSubmission(rs));
                }
            }
        }
        return submissions;
    }

    private Submission getSubmissionById(Connection connection, long submissionId) throws SQLException {
        String sql = """
                SELECT id, exam_id, student_id, score, total_marks, percentage, result_status, answers_detail, submitted_at
                FROM submissions
                WHERE id = ?
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, submissionId);
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return mapSubmission(rs);
                }
            }
        }
        throw new SQLException("Submission not found.");
    }

    private User getUserById(Connection connection, long userId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT id, org_id, name, email, username, password, role FROM users WHERE id = ?")) {
            statement.setLong(1, userId);
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return mapUser(rs);
                }
            }
        }
        return null;
    }

    private Organization getOrganizationById(Connection connection, long orgId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT id, name, invite_code FROM organizations WHERE id = ?")) {
            statement.setLong(1, orgId);
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    Organization organization = new Organization();
                    organization.setId(rs.getLong("id"));
                    organization.setName(rs.getString("name"));
                    organization.setInviteCode(rs.getString("invite_code"));
                    return organization;
                }
            }
        }
        return null;
    }

    private Organization getOrganizationByInviteCode(Connection connection, String inviteCode) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT id, name, invite_code FROM organizations WHERE invite_code = ?")) {
            statement.setString(1, inviteCode);
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    Organization organization = new Organization();
                    organization.setId(rs.getLong("id"));
                    organization.setName(rs.getString("name"));
                    organization.setInviteCode(rs.getString("invite_code"));
                    return organization;
                }
            }
        }
        return null;
    }

    private boolean usernameExists(Connection connection, String username) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("SELECT 1 FROM users WHERE username = ?")) {
            statement.setString(1, username);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next();
            }
        }
    }

    private boolean submissionExists(Connection connection, long studentId, long examId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT 1 FROM submissions WHERE student_id = ? AND exam_id = ?")) {
            statement.setLong(1, studentId);
            statement.setLong(2, examId);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next();
            }
        }
    }

    private void ensureSubmissionResultColumn(Connection connection) throws SQLException {
        if (columnExists(connection, "submissions", "result_status")) {
            return;
        }
        try (PreparedStatement statement = connection.prepareStatement(
                "ALTER TABLE submissions ADD COLUMN result_status VARCHAR(20) NOT NULL DEFAULT 'FAIL' AFTER percentage")) {
            statement.executeUpdate();
        }
    }

    private void ensurePasswordColumnLength(Connection connection) throws SQLException {
        String sql = """
                SELECT CHARACTER_MAXIMUM_LENGTH
                FROM information_schema.columns
                WHERE table_schema = DATABASE()
                  AND table_name = 'users'
                  AND column_name = 'password'
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            if (rs.next() && rs.getInt(1) >= 255) {
                return;
            }
        }

        try (PreparedStatement statement = connection.prepareStatement(
                "ALTER TABLE users MODIFY password VARCHAR(255) NOT NULL")) {
            statement.executeUpdate();
        }
    }

    private boolean columnExists(Connection connection, String tableName, String columnName) throws SQLException {
        String sql = """
                SELECT 1
                FROM information_schema.columns
                WHERE table_schema = DATABASE()
                  AND table_name = ?
                  AND column_name = ?
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, tableName);
            statement.setString(2, columnName);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next();
            }
        }
    }

    private long count(Connection connection, String sql) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            rs.next();
            return rs.getLong(1);
        }
    }

    private User mapUser(ResultSet rs) throws SQLException {
        User user = new User();
        user.setId(rs.getLong("id"));
        user.setOrgId(rs.getLong("org_id"));
        user.setName(rs.getString("name"));
        user.setEmail(rs.getString("email"));
        user.setUsername(rs.getString("username"));
        user.setPassword(rs.getString("password"));
        user.setRole(rs.getString("role"));
        return user;
    }

    private Submission mapSubmission(ResultSet rs) throws SQLException {
        Submission submission = new Submission();
        submission.setId(rs.getLong("id"));
        submission.setExamId(rs.getLong("exam_id"));
        submission.setStudentId(rs.getLong("student_id"));
        submission.setScore(rs.getInt("score"));
        submission.setTotalMarks(rs.getInt("total_marks"));
        submission.setPercentage(rs.getInt("percentage"));
        submission.setResultStatus(rs.getString("result_status"));
        submission.setAnswersDetail(rs.getString("answers_detail"));
        submission.setSubmittedAt(rs.getTimestamp("submitted_at").toInstant().toString());
        return submission;
    }

    private String buildInClause(int size) {
        return String.join(",", java.util.Collections.nCopies(size, "?"));
    }

    private void bindIds(PreparedStatement statement, Iterable<Long> ids) throws SQLException {
        int index = 1;
        for (Long id : ids) {
            statement.setLong(index++, id);
        }
    }

    private String generateInviteCode() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
    }

    private String csvValue(String value) {
        if (value == null) {
            return "\"\"";
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
