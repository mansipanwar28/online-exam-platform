package com.exam.servlet;

import java.io.IOException;
import java.sql.SQLException;

import com.exam.model.User;
import com.exam.util.ServletUtil;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet("/api/admin")
public class AdminServlet extends BaseServlet {
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        request.setCharacterEncoding("UTF-8");
        User currentUser = (User) request.getSession().getAttribute("currentUser");
        if (currentUser == null || !"admin".equals(currentUser.getRole())) {
            ServletUtil.writeError(response, 403, "Admin access required.");
            return;
        }

        String action = request.getParameter("action");
        try {
            if ("addUser".equals(action)) {
                dao.addUser(currentUser.getOrgId(),
                        request.getParameter("name"),
                        request.getParameter("email"),
                        request.getParameter("username"),
                        request.getParameter("password"),
                        request.getParameter("role"));
                ServletUtil.writeJson(response, "{\"success\":true}");
                return;
            }

            if ("deleteUser".equals(action)) {
                dao.deleteUser(currentUser.getOrgId(), Long.parseLong(request.getParameter("userId")));
                ServletUtil.writeJson(response, "{\"success\":true}");
                return;
            }

            if ("updateAssignments".equals(action)) {
                dao.updateAssignments(currentUser.getOrgId(),
                        Long.parseLong(request.getParameter("examId")),
                        request.getParameterValues("assignedStudentIds"));
                ServletUtil.writeJson(response, "{\"success\":true}");
                return;
            }

            ServletUtil.writeError(response, 400, "Unknown admin action.");
        } catch (SQLException ex) {
            ServletUtil.writeError(response, 400, ex.getMessage());
        }
    }
}
