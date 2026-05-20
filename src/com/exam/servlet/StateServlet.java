package com.exam.servlet;

import java.io.IOException;
import java.sql.SQLException;

import com.exam.model.User;
import com.exam.util.ServletUtil;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet("/api/state")
public class StateServlet extends BaseServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        try {
            User currentUser = (User) request.getSession().getAttribute("currentUser");
            ServletUtil.writeJson(response, dao.buildStateJson(currentUser));
        } catch (SQLException ex) {
            ServletUtil.writeError(response, 500, ex.getMessage());
        }
    }
}
