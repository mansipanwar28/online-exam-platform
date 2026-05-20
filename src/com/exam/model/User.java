package com.exam.model;

import com.exam.util.JsonUtil;

public class User {
    private long id;
    private long orgId;
    private String name;
    private String email;
    private String username;
    private String password;
    private String role;

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getOrgId() {
        return orgId;
    }

    public void setOrgId(long orgId) {
        this.orgId = orgId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String toJson() {
        return "{"
                + "\"id\":" + JsonUtil.quote(String.valueOf(id)) + ","
                + "\"orgId\":" + JsonUtil.quote(String.valueOf(orgId)) + ","
                + "\"name\":" + JsonUtil.quote(name) + ","
                + "\"email\":" + JsonUtil.quote(email) + ","
                + "\"username\":" + JsonUtil.quote(username) + ","
                + "\"role\":" + JsonUtil.quote(role)
                + "}";
    }
}
