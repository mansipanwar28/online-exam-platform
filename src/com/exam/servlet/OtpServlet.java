package com.exam.servlet;

import java.io.IOException;
import java.security.SecureRandom;
import java.time.Instant;

import com.exam.util.JsonUtil;
import com.exam.util.ServletUtil;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebServlet("/api/otp")
public class OtpServlet extends HttpServlet {
    public static final String OTP_EMAIL = "emailOtp.email";
    public static final String OTP_CODE = "emailOtp.code";
    public static final String OTP_EXPIRES_AT = "emailOtp.expiresAt";

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final long OTP_TTL_SECONDS = 10 * 60;

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        request.setCharacterEncoding("UTF-8");
        String action = request.getParameter("action");
        if (!"send".equals(action)) {
            ServletUtil.writeError(response, 400, "Unknown OTP action.");
            return;
        }

        String email = normalizeEmail(request.getParameter("email"));
        if (email.isBlank() || !isValidEmail(email)) {
            ServletUtil.writeError(response, 400, "Enter a valid email address before requesting OTP.");
            return;
        }

        String code = String.format("%06d", RANDOM.nextInt(1_000_000));
        HttpSession session = request.getSession();
        session.setAttribute(OTP_EMAIL, email);
        session.setAttribute(OTP_CODE, code);
        session.setAttribute(OTP_EXPIRES_AT, Instant.now().plusSeconds(OTP_TTL_SECONDS).toEpochMilli());

        ServletUtil.writeJson(response, "{"
                + "\"success\":true,"
                + "\"message\":" + JsonUtil.quote("OTP generated for " + email + ".") + ","
                + "\"expiresInSeconds\":" + OTP_TTL_SECONDS + ","
                + "\"devOtp\":" + JsonUtil.quote(code)
                + "}");
    }

    public static boolean verifySessionOtp(HttpSession session, String email, String code) {
        if (session == null || email == null || code == null) {
            return false;
        }

        Object storedEmail = session.getAttribute(OTP_EMAIL);
        Object storedCode = session.getAttribute(OTP_CODE);
        Object expiresAt = session.getAttribute(OTP_EXPIRES_AT);
        if (!(storedEmail instanceof String) || !(storedCode instanceof String) || !(expiresAt instanceof Long)) {
            return false;
        }

        boolean matches = normalizeEmail(email).equals(storedEmail)
                && code.trim().equals(storedCode)
                && Instant.now().toEpochMilli() <= (Long) expiresAt;
        if (matches) {
            clearSessionOtp(session);
        }
        return matches;
    }

    public static void clearSessionOtp(HttpSession session) {
        if (session == null) {
            return;
        }
        session.removeAttribute(OTP_EMAIL);
        session.removeAttribute(OTP_CODE);
        session.removeAttribute(OTP_EXPIRES_AT);
    }

    private static String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase();
    }

    private boolean isValidEmail(String email) {
        return email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    }
}
