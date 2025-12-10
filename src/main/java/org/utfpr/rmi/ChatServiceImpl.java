package org.utfpr.rmi;

import org.utfpr.model.*;
import org.utfpr.server.DatabaseManager;

import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.sql.SQLException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class ChatServiceImpl extends UnicastRemoteObject implements ChatService {

    private final DatabaseManager db;
    private final Map<Integer, List<Message>> groupMessages;

    public ChatServiceImpl(DatabaseManager db) throws RemoteException {
        super();
        this.db = db;
        this.groupMessages = new ConcurrentHashMap<>();
    }

    // ==================== AUTENTICACAO ====================

    @Override
    public User register(String username, String password) throws RemoteException {
        try {
            return db.registerUser(username, password);
        } catch (SQLException e) {
            System.err.println("Erro ao registrar usuario: " + e.getMessage());
            return null;
        }
    }

    @Override
    public User login(String username, String password) throws RemoteException {
        try {
            return db.loginUser(username, password);
        } catch (SQLException e) {
            System.err.println("Erro ao fazer login: " + e.getMessage());
            return null;
        }
    }

    // ==================== GRUPOS ====================

    @Override
    public Group createGroup(String groupName, int adminUserId) throws RemoteException {
        try {
            Group group = db.createGroup(groupName, adminUserId);
            if (group != null) {
                groupMessages.put(group.getId(), new ArrayList<>());
            }
            return group;
        } catch (SQLException e) {
            System.err.println("Erro ao criar grupo: " + e.getMessage());
            return null;
        }
    }

    @Override
    public boolean deleteGroup(int groupId, int userId) throws RemoteException {
        try {
            Group group = db.getGroupById(groupId);
            if (group == null) {
                return false;
            }

            Role role = db.getUserRoleInGroup(groupId, userId);
            if (role != Role.ADMIN) {
                System.err.println("Usuario nao tem permissao para deletar o grupo");
                return false;
            }

            boolean deleted = db.deleteGroup(groupId);
            if (deleted) {
                groupMessages.remove(groupId);
            }
            return deleted;
        } catch (SQLException e) {
            System.err.println("Erro ao deletar grupo: " + e.getMessage());
            return false;
        }
    }

    @Override
    public List<Group> listAllGroups() throws RemoteException {
        try {
            return db.listAllGroups();
        } catch (SQLException e) {
            System.err.println("Erro ao listar grupos: " + e.getMessage());
            return new ArrayList<>();
        }
    }

    @Override
    public List<Group> listUserGroups(int userId) throws RemoteException {
        try {
            return db.listUserGroups(userId);
        } catch (SQLException e) {
            System.err.println("Erro ao listar grupos do usuario: " + e.getMessage());
            return new ArrayList<>();
        }
    }

    // ==================== MEMBROS DO GRUPO ====================

    @Override
    public boolean joinGroup(int groupId, int userId) throws RemoteException {
        try {
            if (db.isMemberOfGroup(groupId, userId)) {
                return false;
            }
            return db.addMemberToGroup(groupId, userId, Role.MEMBRO);
        } catch (SQLException e) {
            System.err.println("Erro ao entrar no grupo: " + e.getMessage());
            return false;
        }
    }

    @Override
    public boolean leaveGroup(int groupId, int userId) throws RemoteException {
        try {
            Role role = db.getUserRoleInGroup(groupId, userId);
            if (role == Role.ADMIN) {
                System.err.println("Admin nao pode sair do grupo. Delete o grupo ou transfira a administracao.");
                return false;
            }
            return db.removeMemberFromGroup(groupId, userId);
        } catch (SQLException e) {
            System.err.println("Erro ao sair do grupo: " + e.getMessage());
            return false;
        }
    }

    @Override
    public boolean removeMember(int groupId, int userIdToRemove, int requestingUserId) throws RemoteException {
        try {
            Role requestingRole = db.getUserRoleInGroup(groupId, requestingUserId);
            Role targetRole = db.getUserRoleInGroup(groupId, userIdToRemove);

            if (requestingRole == null || targetRole == null) {
                return false;
            }

            if (targetRole == Role.ADMIN) {
                System.err.println("Nao e possivel remover o admin do grupo");
                return false;
            }

            if (requestingRole == Role.ADMIN || requestingRole == Role.MODERADOR) {
                if (requestingRole == Role.MODERADOR && targetRole == Role.MODERADOR) {
                    System.err.println("Moderador nao pode remover outro moderador");
                    return false;
                }
                return db.removeMemberFromGroup(groupId, userIdToRemove);
            }

            return false;
        } catch (SQLException e) {
            System.err.println("Erro ao remover membro: " + e.getMessage());
            return false;
        }
    }

    @Override
    public boolean promoteMember(int groupId, int userIdToPromote, int requestingUserId) throws RemoteException {
        try {
            Role requestingRole = db.getUserRoleInGroup(groupId, requestingUserId);
            Role targetRole = db.getUserRoleInGroup(groupId, userIdToPromote);

            if (requestingRole != Role.ADMIN) {
                System.err.println("Apenas o admin pode promover membros");
                return false;
            }

            if (targetRole == null) {
                return false;
            }

            if (targetRole == Role.MEMBRO) {
                return db.updateMemberRole(groupId, userIdToPromote, Role.MODERADOR);
            }

            return false;
        } catch (SQLException e) {
            System.err.println("Erro ao promover membro: " + e.getMessage());
            return false;
        }
    }

    @Override
    public boolean demoteMember(int groupId, int userIdToDemote, int requestingUserId) throws RemoteException {
        try {
            Role requestingRole = db.getUserRoleInGroup(groupId, requestingUserId);
            Role targetRole = db.getUserRoleInGroup(groupId, userIdToDemote);

            if (requestingRole != Role.ADMIN) {
                System.err.println("Apenas o admin pode rebaixar membros");
                return false;
            }

            if (targetRole == null) {
                return false;
            }

            if (targetRole == Role.MODERADOR) {
                return db.updateMemberRole(groupId, userIdToDemote, Role.MEMBRO);
            }

            return false;
        } catch (SQLException e) {
            System.err.println("Erro ao rebaixar membro: " + e.getMessage());
            return false;
        }
    }

    @Override
    public List<GroupMember> listGroupMembers(int groupId) throws RemoteException {
        try {
            return db.listGroupMembers(groupId);
        } catch (SQLException e) {
            System.err.println("Erro ao listar membros: " + e.getMessage());
            return new ArrayList<>();
        }
    }

    @Override
    public Role getUserRoleInGroup(int groupId, int userId) throws RemoteException {
        try {
            return db.getUserRoleInGroup(groupId, userId);
        } catch (SQLException e) {
            System.err.println("Erro ao buscar role do usuario: " + e.getMessage());
            return null;
        }
    }

    // ==================== MENSAGENS ====================

    @Override
    public boolean sendMessage(int groupId, int userId, String content) throws RemoteException {
        try {
            if (!db.isMemberOfGroup(groupId, userId)) {
                System.err.println("Usuario nao e membro do grupo");
                return false;
            }

            User user = db.getUserById(userId);
            if (user == null) {
                return false;
            }

            Message message = new Message(groupId, userId, user.getUsername(), content);

            groupMessages.computeIfAbsent(groupId, k -> new ArrayList<>());
            groupMessages.get(groupId).add(message);

            return true;
        } catch (SQLException e) {
            System.err.println("Erro ao enviar mensagem: " + e.getMessage());
            return false;
        }
    }

    @Override
    public List<Message> getMessages(int groupId) throws RemoteException {
        List<Message> messages = groupMessages.get(groupId);
        return messages != null ? new ArrayList<>(messages) : new ArrayList<>();
    }

    @Override
    public List<Message> getMessagesSince(int groupId, int lastMessageIndex) throws RemoteException {
        List<Message> messages = groupMessages.get(groupId);
        if (messages == null || lastMessageIndex >= messages.size()) {
            return new ArrayList<>();
        }
        return new ArrayList<>(messages.subList(lastMessageIndex, messages.size()));
    }
}
