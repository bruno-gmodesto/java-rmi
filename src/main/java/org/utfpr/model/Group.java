package org.utfpr.model;

import java.io.Serializable;

public class Group implements Serializable {
    private static final long serialVersionUID = 1L;

    private int id;
    private String name;
    private int adminId;

    public Group() {}

    public Group(int id, String name, int adminId) {
        this.id = id;
        this.name = name;
        this.adminId = adminId;
    }

    public Group(String name, int adminId) {
        this.name = name;
        this.adminId = adminId;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getAdminId() {
        return adminId;
    }

    public void setAdminId(int adminId) {
        this.adminId = adminId;
    }

    @Override
    public String toString() {
        return name;
    }
}
