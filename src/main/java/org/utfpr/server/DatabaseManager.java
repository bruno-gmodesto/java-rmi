package org.utfpr.server;

import org.utfpr.model.*;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class DatabaseManager {

    private static final String URL = "jdbc:mysql://localhost:3306/chat_rmi";
    private static final String USER = "root";
    private static final String PASSWORD = "root";

    private Connection connection;

    public DatabaseManager() throws SQLException {
        connect();
        createTablesIfNotExist();
    }

    private void connect() throws SQLException {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            connection = DriverManager.getConnection(URL, USER, PASSWORD);
            System.out.println("Conexao com banco de dados estabelecida.");
        } catch (ClassNotFoundException e) {
            throw new SQLException("Driver MySQL nao encontrado", e);
        }
    }

    private void createTablesIfNotExist() throws SQLException {
        String createUsers = """
            CREATE TABLE IF NOT EXISTS users (
                id INT AUTO_INCREMENT PRIMARY KEY,
                username VARCHAR(50) UNIQUE NOT NULL,
                password VARCHAR(100) NOT NULL
            )
        """;

        String createGroups = """
            CREATE TABLE IF NOT EXISTS groups_chat (
                id INT AUTO_INCREMENT PRIMARY KEY,
                name VARCHAR(100) NOT NULL,
                admin_id INT NOT NULL,
                FOREIGN KEY (admin_id) REFERENCES users(id)
            )
        """;

        String createGroupMembers = """
            CREATE TABLE IF NOT EXISTS group_members (
                id INT AUTO_INCREMENT PRIMARY KEY,
                group_id INT NOT NULL,
                user_id INT NOT NULL,
                role VARCHAR(20) NOT NULL,
                FOREIGN KEY (group_id) REFERENCES groups_chat(id) ON DELETE CASCADE,
                FOREIGN KEY (user_id) REFERENCES users(id),
                UNIQUE(group_id, user_id)
            )
        """;

        try (Statement stmt = connection.createStatement()) {
            stmt.execute(createUsers);
            stmt.execute(createGroups);
            stmt.execute(createGroupMembers);
            System.out.println("Tabelas verificadas/criadas com sucesso.");
        }
    }

    // ==================== USUARIOS ====================

    public User registerUser(String username, String password) throws SQLException {
        String sql = "INSERT INTO users (username, password) VALUES (?, ?)";
        try (PreparedStatement stmt = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setString(1, username);
            stmt.setString(2, password);
            stmt.executeUpdate();

            ResultSet rs = stmt.getGeneratedKeys();
            if (rs.next()) {
                return new User(rs.getInt(1), username, password);
            }
        }
        return null;
    }

    public User loginUser(String username, String password) throws SQLException {
        String sql = "SELECT id, username, password FROM users WHERE username = ? AND password = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, username);
            stmt.setString(2, password);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return new User(rs.getInt("id"), rs.getString("username"), rs.getString("password"));
            }
        }
        return null;
    }

    public User getUserById(int userId) throws SQLException {
        String sql = "SELECT id, username, password FROM users WHERE id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return new User(rs.getInt("id"), rs.getString("username"), rs.getString("password"));
            }
        }
        return null;
    }

    // ==================== GRUPOS ====================

    public Group createGroup(String name, int adminId) throws SQLException {
        String sql = "INSERT INTO groups_chat (name, admin_id) VALUES (?, ?)";
        try (PreparedStatement stmt = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setString(1, name);
            stmt.setInt(2, adminId);
            stmt.executeUpdate();

            ResultSet rs = stmt.getGeneratedKeys();
            if (rs.next()) {
                int groupId = rs.getInt(1);
                addMemberToGroup(groupId, adminId, Role.ADMIN);
                return new Group(groupId, name, adminId);
            }
        }
        return null;
    }

    public boolean deleteGroup(int groupId) throws SQLException {
        String sql = "DELETE FROM groups_chat WHERE id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, groupId);
            return stmt.executeUpdate() > 0;
        }
    }

    public Group getGroupById(int groupId) throws SQLException {
        String sql = "SELECT id, name, admin_id FROM groups_chat WHERE id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, groupId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return new Group(rs.getInt("id"), rs.getString("name"), rs.getInt("admin_id"));
            }
        }
        return null;
    }

    public List<Group> listAllGroups() throws SQLException {
        List<Group> groups = new ArrayList<>();
        String sql = "SELECT id, name, admin_id FROM groups_chat";
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                groups.add(new Group(rs.getInt("id"), rs.getString("name"), rs.getInt("admin_id")));
            }
        }
        return groups;
    }

    public List<Group> listUserGroups(int userId) throws SQLException {
        List<Group> groups = new ArrayList<>();
        String sql = """
            SELECT g.id, g.name, g.admin_id
            FROM groups_chat g
            INNER JOIN group_members gm ON g.id = gm.group_id
            WHERE gm.user_id = ?
        """;
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                groups.add(new Group(rs.getInt("id"), rs.getString("name"), rs.getInt("admin_id")));
            }
        }
        return groups;
    }

    // ==================== MEMBROS ====================

    public boolean addMemberToGroup(int groupId, int userId, Role role) throws SQLException {
        String sql = "INSERT INTO group_members (group_id, user_id, role) VALUES (?, ?, ?)";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, groupId);
            stmt.setInt(2, userId);
            stmt.setString(3, role.name());
            return stmt.executeUpdate() > 0;
        }
    }

    public boolean removeMemberFromGroup(int groupId, int userId) throws SQLException {
        String sql = "DELETE FROM group_members WHERE group_id = ? AND user_id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, groupId);
            stmt.setInt(2, userId);
            return stmt.executeUpdate() > 0;
        }
    }

    public boolean updateMemberRole(int groupId, int userId, Role newRole) throws SQLException {
        String sql = "UPDATE group_members SET role = ? WHERE group_id = ? AND user_id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, newRole.name());
            stmt.setInt(2, groupId);
            stmt.setInt(3, userId);
            return stmt.executeUpdate() > 0;
        }
    }

    public Role getUserRoleInGroup(int groupId, int userId) throws SQLException {
        String sql = "SELECT role FROM group_members WHERE group_id = ? AND user_id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, groupId);
            stmt.setInt(2, userId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return Role.valueOf(rs.getString("role"));
            }
        }
        return null;
    }

    public List<GroupMember> listGroupMembers(int groupId) throws SQLException {
        List<GroupMember> members = new ArrayList<>();
        String sql = """
            SELECT gm.id, gm.group_id, gm.user_id, u.username, gm.role
            FROM group_members gm
            INNER JOIN users u ON gm.user_id = u.id
            WHERE gm.group_id = ?
        """;
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, groupId);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                GroupMember member = new GroupMember(
                    rs.getInt("id"),
                    rs.getInt("group_id"),
                    rs.getInt("user_id"),
                    rs.getString("username"),
                    Role.valueOf(rs.getString("role"))
                );
                members.add(member);
            }
        }
        return members;
    }

    public boolean isMemberOfGroup(int groupId, int userId) throws SQLException {
        String sql = "SELECT 1 FROM group_members WHERE group_id = ? AND user_id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, groupId);
            stmt.setInt(2, userId);
            return stmt.executeQuery().next();
        }
    }

    public void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}
