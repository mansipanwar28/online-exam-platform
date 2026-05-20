package com.exam.servlet;

import java.io.IOException;
import java.sql.SQLException;

import com.exam.model.Submission;
import com.exam.model.User;
import com.exam.util.ServletUtil;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet("/api/exams")
public class ExamServlet extends BaseServlet {
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        request.setCharacterEncoding("UTF-8");
        User currentUser = (User) request.getSession().getAttribute("currentUser");
        if (currentUser == null) {
            ServletUtil.writeError(response, 401, "Please login first.");
            return;
        }

        String action = request.getParameter("action");
        try {
            if ("saveExam".equals(action) && "examiner".equals(currentUser.getRole())) {
                dao.saveExam(
                        currentUser.getOrgId(),
                        currentUser.getId(),
                        request.getParameter("examId"),
                        request.getParameter("title"),
                        request.getParameter("description"),
                        Integer.parseInt(request.getParameter("timeLimit")),
                        request.getParameter("startAt"),
                        request.getParameter("endAt"),
                        request.getParameterValues("questionText"),
                        request.getParameterValues("optionA"),
                        request.getParameterValues("optionB"),
                        request.getParameterValues("optionC"),
                        request.getParameterValues("optionD"),
                        request.getParameterValues("correctOption"),
                        request.getParameterValues("marks"),
                        request.getParameterValues("assignedStudentIds"));
                ServletUtil.writeJson(response, "{\"success\":true}");
                return;
            }

            if ("deleteExam".equals(action) && "examiner".equals(currentUser.getRole())) {
                dao.deleteExam(currentUser.getOrgId(), currentUser.getId(), Long.parseLong(request.getParameter("examId")));
                ServletUtil.writeJson(response, "{\"success\":true}");
                return;
            }

            if ("submitExam".equals(action) && "student".equals(currentUser.getRole())) {
                Submission submission = dao.submitExam(currentUser.getId(),
                        Long.parseLong(request.getParameter("examId")),
                        request.getParameterValues("answers"));
                ServletUtil.writeJson(response, "{"
                        + "\"success\":true,"
                        + "\"submission\":" + submission.toJson()
                        + "}");
                return;
            }

            ServletUtil.writeError(response, 400, "Unknown exam action.");
        } catch (SQLException ex) {
            ServletUtil.writeError(response, 400, ex.getMessage());
        }
    }
}
