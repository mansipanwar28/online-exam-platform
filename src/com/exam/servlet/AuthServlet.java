package com.exam.servlet;

import java.io.IOException;
import java.sql.SQLException;

import com.exam.model.Organization;
import com.exam.model.User;
import com.exam.util.JsonUtil;
import com.exam.util.ServletUtil;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet("/api/auth")
public class AuthServlet extends BaseServlet {
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        request.setCharacterEncoding("UTF-8");
        String action = request.getParameter("action");

        try {
            if ("login".equals(action)) {
                login(request, response);
                return;
            }
            if ("register".equals(action)) {
                register(request, response);
                return;
            }
            if ("logout".equals(action)) {
                request.getSession().invalidate();
                ServletUtil.writeJson(response, "{\"success\":true}");
                return;
            }
            ServletUtil.writeError(response, 400, "Unknown auth action.");
        } catch (SQLException ex) {
            ServletUtil.writeError(response, 400, ex.getMessage());
        }
    }

    private void login(HttpServletRequest request, HttpServletResponse response) throws SQLException, IOException {
        String username = request.getParameter("username");
        String password = request.getParameter("password");
        username = username == null ? "" : username.trim();
        password = password == null ? "" : password.trim();
        User user = dao.authenticate(username, password);
        if (user == null) {
            ServletUtil.writeError(response, 401, "Invalid credentials.");
            return;
        }
        request.getSession().setAttribute("currentUser", user);
        Organization organization = dao.getOrganizationForUser(user.getOrgId());
        ServletUtil.writeJson(response, "{"
                + "\"success\":true,"
                + "\"currentUser\":" + user.toJson() + ","
                + "\"organization\":" + (organization == null ? "null" : organization.toJson())
                + "}");
    }

    private void register(HttpServletRequest request, HttpServletResponse response) throws SQLException, IOException {
        String name = request.getParameter("name");
        String email = request.getParameter("email");
        String username = request.getParameter("username");
        String password = request.getParameter("password");
        String role = request.getParameter("role");
        String inviteCode = request.getParameter("inviteCode");
        String orgName = request.getParameter("orgName");
        String emailOtp = request.getParameter("emailOtp");

        if (name == null || email == null || username == null || password == null || role == null
                || name.isBlank() || email.isBlank() || username.isBlank() || password.isBlank()) {
            ServletUtil.writeError(response, 400, "Please fill all fields.");
            return;
        }
        if (!OtpServlet.verifySessionOtp(request.getSession(false), email, emailOtp)) {
            ServletUtil.writeError(response, 400, "Invalid or expired email OTP.");
            return;
        }

        User user = dao.register(name.trim(), email.trim(), username.trim(), password.trim(), role.trim(),
                inviteCode == null ? "" : inviteCode.trim(),
                orgName == null || orgName.isBlank() ? "My Institute" : orgName.trim());
        Organization organization = dao.getOrganizationForUser(user.getOrgId());

        ServletUtil.writeJson(response, "{"
                + "\"success\":true,"
                + "\"message\":" + JsonUtil.quote("Registration successful.") + ","
                + "\"organization\":" + (organization == null ? "null" : organization.toJson())
                + "}");
    }
}
