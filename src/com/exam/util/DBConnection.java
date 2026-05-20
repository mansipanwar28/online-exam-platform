package com.exam.util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class DBConnection {
    private static final String DEFAULT_URL =
            "jdbc:mysql://localhost:3306/examination_system?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Kolkata";
    private static final String DEFAULT_USER = "root";
    private static final String DEFAULT_PASSWORD = "mansi28";

    static {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException ex) {
            throw new ExceptionInInitializerError("MySQL JDBC driver not found. Add mysql-connector-j to the project.");
        }
    }

    private DBConnection() {
    }

    public static Connection getConnection() throws SQLException {
        String url = valueOrDefault(System.getenv("OES_DB_URL"), DEFAULT_URL);
        String user = valueOrDefault(System.getenv("OES_DB_USER"), DEFAULT_USER);
        String password = valueOrDefault(System.getenv("OES_DB_PASSWORD"), DEFAULT_PASSWORD);
        return DriverManager.getConnection(url, user, password);
    }

    private static String valueOrDefault(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }
}
