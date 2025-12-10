package org.utfpr.model;

import java.io.Serializable;

public class GroupMember implements Serializable {
    private static final long serialVersionUID = 1L;

    private int id;
    private int groupId;
    private int userId;
    private String username;
    private Role role;

    public GroupMember() {}

    public GroupMember(int groupId, int userId, Role role) {
        this.groupId = groupId;
        this.userId = userId;
        this.role = role;
    }

    public GroupMember(int id, int groupId, int userId, String username, Role role) {
        this.id = id;
        this.groupId = groupId;
        this.userId = userId;
        this.username = username;
        this.role = role;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getGroupId() {
        return groupId;
    }

    public void setGroupId(int groupId) {
        this.groupId = groupId;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    @Override
    public String toString() {
        return username + " [" + role + "]";
    }
}
