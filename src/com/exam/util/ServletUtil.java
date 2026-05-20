package com.exam.util;

import java.io.IOException;

import jakarta.servlet.http.HttpServletResponse;

public final class ServletUtil {
    private ServletUtil() {
    }

    public static void writeJson(HttpServletResponse response, String json) throws IOException {
        response.setCharacterEncoding("UTF-8");
        response.setContentType("application/json");
        response.getWriter().write(json);
    }

    public static void writeError(HttpServletResponse response, int statusCode, String message) throws IOException {
        response.setStatus(statusCode);
        writeJson(response, "{\"success\":false,\"message\":" + JsonUtil.quote(message) + "}");
    }
}
