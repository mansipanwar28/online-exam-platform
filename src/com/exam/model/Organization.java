package com.exam.model;

import com.exam.util.JsonUtil;

public class Organization {
    private long id;
    private String name;
    private String inviteCode;

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getInviteCode() {
        return inviteCode;
    }

    public void setInviteCode(String inviteCode) {
        this.inviteCode = inviteCode;
    }

    public String toJson() {
        return "{"
                + "\"id\":" + JsonUtil.quote(String.valueOf(id)) + ","
                + "\"name\":" + JsonUtil.quote(name) + ","
                + "\"inviteCode\":" + JsonUtil.quote(inviteCode)
                + "}";
    }
}
