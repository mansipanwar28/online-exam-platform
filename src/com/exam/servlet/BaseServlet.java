package com.exam.servlet;

import java.io.IOException;
import java.sql.SQLException;

import com.exam.dao.ExamSystemDao;
import com.exam.util.ServletUtil;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public abstract class BaseServlet extends HttpServlet {
    protected final ExamSystemDao dao = new ExamSystemDao();

    @Override
    protected void service(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        try {
            dao.ensureDemoData();
            super.service(request, response);
        } catch (SQLException ex) {
            writeServerError(response, "Database error: " + ex.getMessage());
        } catch (RuntimeException ex) {
            writeServerError(response, "Server error: " + ex.getMessage());
        }
    }

    private void writeServerError(HttpServletResponse response, String message) throws IOException {
        if (!response.isCommitted()) {
            ServletUtil.writeError(response, 500, message);
        }
    }
}
