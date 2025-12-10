package org.utfpr.rmi;

import org.utfpr.model.*;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

public interface ChatService extends Remote {

    // ==================== AUTENTICACAO ====================

    User register(String username, String password) throws RemoteException;

    User login(String username, String password) throws RemoteException;

    // ==================== GRUPOS ====================

    Group createGroup(String groupName, int adminUserId) throws RemoteException;

    boolean deleteGroup(int groupId, int userId) throws RemoteException;

    List<Group> listAllGroups() throws RemoteException;

    List<Group> listUserGroups(int userId) throws RemoteException;

    // ==================== MEMBROS DO GRUPO ====================

    boolean joinGroup(int groupId, int userId) throws RemoteException;

    boolean leaveGroup(int groupId, int userId) throws RemoteException;

    boolean removeMember(int groupId, int userIdToRemove, int requestingUserId) throws RemoteException;

    boolean promoteMember(int groupId, int userIdToPromote, int requestingUserId) throws RemoteException;

    boolean demoteMember(int groupId, int userIdToDemote, int requestingUserId) throws RemoteException;

    List<GroupMember> listGroupMembers(int groupId) throws RemoteException;

    Role getUserRoleInGroup(int groupId, int userId) throws RemoteException;

    // ==================== MENSAGENS ====================

    boolean sendMessage(int groupId, int userId, String content) throws RemoteException;

    List<Message> getMessages(int groupId) throws RemoteException;

    List<Message> getMessagesSince(int groupId, int lastMessageIndex) throws RemoteException;
}
