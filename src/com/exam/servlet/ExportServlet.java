package com.exam.servlet;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;

import com.exam.model.User;
import com.exam.util.ServletUtil;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet("/api/export")
public class ExportServlet extends BaseServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        User currentUser = (User) request.getSession().getAttribute("currentUser");
        if (currentUser == null) {
            ServletUtil.writeError(response, 401, "Please login first.");
            return;
        }

        String examId = request.getParameter("examId");
        if (examId == null || examId.isBlank()) {
            ServletUtil.writeError(response, 400, "Exam id is required.");
            return;
        }

        try {
            String csv = dao.buildExamResultsCsv(currentUser.getOrgId(), Long.parseLong(examId));
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.setContentType("text/csv");
            response.setHeader("Content-Disposition", "attachment; filename=\"exam_" + examId + "_results.csv\"");
            response.getWriter().write(csv);
        } catch (SQLException ex) {
            ServletUtil.writeError(response, 400, ex.getMessage());
        }
    }
}
