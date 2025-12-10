package org.utfpr.client;

import org.utfpr.model.*;
import org.utfpr.rmi.ChatService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.awt.event.*;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.util.List;

public class ChatClient extends JFrame {

    private static final String HOST = "localhost";
    private static final int PORT = 1099;
    private static final String SERVICE_NAME = "ChatService";

    private ChatService chatService;
    private User currentUser;
    private Group currentGroup;
    private int lastMessageIndex = 0;

    // Componentes da tela de login
    private JPanel loginPanel;
    private JTextField loginUsernameField;
    private JPasswordField loginPasswordField;

    // Componentes da tela principal
    private JPanel mainPanel;
    private DefaultListModel<Group> groupListModel;
    private JList<Group> groupList;
    private DefaultListModel<GroupMember> memberListModel;
    private JList<GroupMember> memberList;
    private JTextArea chatArea;
    private JTextField messageField;
    private JLabel statusLabel;
    private JLabel groupInfoLabel;

    private Timer messageTimer;

    public ChatClient() {
        super("Chat RMI");
        connectToServer();
        initComponents();
    }

    private void connectToServer() {
        try {
            Registry registry = LocateRegistry.getRegistry(HOST, PORT);
            chatService = (ChatService) registry.lookup(SERVICE_NAME);
            System.out.println("Conectado ao servidor RMI");
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this,
                "Erro ao conectar ao servidor: " + e.getMessage(),
                "Erro de Conexao",
                JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }
    }

    private void initComponents() {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(900, 600);
        setLocationRelativeTo(null);

        createLoginPanel();
        createMainPanel();

        add(loginPanel);

        setVisible(true);
    }

    private void createLoginPanel() {
        loginPanel = new JPanel(new GridBagLayout());
        loginPanel.setBorder(new EmptyBorder(20, 20, 20, 20));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JLabel titleLabel = new JLabel("Chat RMI - Login");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 24));
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        gbc.anchor = GridBagConstraints.CENTER;
        loginPanel.add(titleLabel, gbc);

        gbc.gridwidth = 1;
        gbc.anchor = GridBagConstraints.WEST;

        gbc.gridx = 0;
        gbc.gridy = 1;
        loginPanel.add(new JLabel("Usuario:"), gbc);

        loginUsernameField = new JTextField(20);
        gbc.gridx = 1;
        loginPanel.add(loginUsernameField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 2;
        loginPanel.add(new JLabel("Senha:"), gbc);

        loginPasswordField = new JPasswordField(20);
        gbc.gridx = 1;
        loginPanel.add(loginPasswordField, gbc);

        JPanel buttonPanel = new JPanel(new FlowLayout());
        JButton loginButton = new JButton("Entrar");
        JButton registerButton = new JButton("Cadastrar");

        loginButton.addActionListener(e -> doLogin());
        registerButton.addActionListener(e -> doRegister());

        loginPasswordField.addActionListener(e -> doLogin());

        buttonPanel.add(loginButton);
        buttonPanel.add(registerButton);

        gbc.gridx = 0;
        gbc.gridy = 3;
        gbc.gridwidth = 2;
        loginPanel.add(buttonPanel, gbc);
    }

    private void createMainPanel() {
        mainPanel = new JPanel(new BorderLayout(5, 5));
        mainPanel.setBorder(new EmptyBorder(10, 10, 10, 10));

        // Painel esquerdo - Lista de grupos
        JPanel leftPanel = new JPanel(new BorderLayout(5, 5));
        leftPanel.setPreferredSize(new Dimension(200, 0));
        leftPanel.setBorder(new TitledBorder("Grupos"));

        groupListModel = new DefaultListModel<>();
        groupList = new JList<>(groupListModel);
        groupList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        groupList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                selectGroup(groupList.getSelectedValue());
            }
        });

        JScrollPane groupScrollPane = new JScrollPane(groupList);
        leftPanel.add(groupScrollPane, BorderLayout.CENTER);

        JPanel groupButtonPanel = new JPanel(new GridLayout(3, 1, 2, 2));
        JButton createGroupBtn = new JButton("Criar Grupo");
        JButton joinGroupBtn = new JButton("Entrar em Grupo");
        JButton leaveGroupBtn = new JButton("Sair do Grupo");

        createGroupBtn.addActionListener(e -> createGroup());
        joinGroupBtn.addActionListener(e -> joinGroup());
        leaveGroupBtn.addActionListener(e -> leaveGroup());

        groupButtonPanel.add(createGroupBtn);
        groupButtonPanel.add(joinGroupBtn);
        groupButtonPanel.add(leaveGroupBtn);
        leftPanel.add(groupButtonPanel, BorderLayout.SOUTH);

        // Painel central - Chat
        JPanel centerPanel = new JPanel(new BorderLayout(5, 5));

        groupInfoLabel = new JLabel("Selecione um grupo");
        groupInfoLabel.setFont(new Font("Arial", Font.BOLD, 14));
        groupInfoLabel.setBorder(new EmptyBorder(5, 5, 5, 5));
        centerPanel.add(groupInfoLabel, BorderLayout.NORTH);

        chatArea = new JTextArea();
        chatArea.setEditable(false);
        chatArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        chatArea.setLineWrap(true);
        chatArea.setWrapStyleWord(true);
        JScrollPane chatScrollPane = new JScrollPane(chatArea);
        centerPanel.add(chatScrollPane, BorderLayout.CENTER);

        JPanel messagePanel = new JPanel(new BorderLayout(5, 0));
        messageField = new JTextField();
        messageField.addActionListener(e -> sendMessage());
        JButton sendButton = new JButton("Enviar");
        sendButton.addActionListener(e -> sendMessage());

        messagePanel.add(messageField, BorderLayout.CENTER);
        messagePanel.add(sendButton, BorderLayout.EAST);
        centerPanel.add(messagePanel, BorderLayout.SOUTH);

        // Painel direito - Membros
        JPanel rightPanel = new JPanel(new BorderLayout(5, 5));
        rightPanel.setPreferredSize(new Dimension(180, 0));
        rightPanel.setBorder(new TitledBorder("Membros"));

        memberListModel = new DefaultListModel<>();
        memberList = new JList<>(memberListModel);
        memberList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JScrollPane memberScrollPane = new JScrollPane(memberList);
        rightPanel.add(memberScrollPane, BorderLayout.CENTER);

        JPanel memberButtonPanel = new JPanel(new GridLayout(4, 1, 2, 2));
        JButton promoteBtn = new JButton("Promover");
        JButton demoteBtn = new JButton("Rebaixar");
        JButton removeBtn = new JButton("Remover");
        JButton deleteGroupBtn = new JButton("Apagar Grupo");

        promoteBtn.addActionListener(e -> promoteMember());
        demoteBtn.addActionListener(e -> demoteMember());
        removeBtn.addActionListener(e -> removeMember());
        deleteGroupBtn.addActionListener(e -> deleteGroup());

        memberButtonPanel.add(promoteBtn);
        memberButtonPanel.add(demoteBtn);
        memberButtonPanel.add(removeBtn);
        memberButtonPanel.add(deleteGroupBtn);
        rightPanel.add(memberButtonPanel, BorderLayout.SOUTH);

        // Status bar
        statusLabel = new JLabel("Conectado");
        statusLabel.setBorder(new EmptyBorder(5, 5, 5, 5));

        mainPanel.add(leftPanel, BorderLayout.WEST);
        mainPanel.add(centerPanel, BorderLayout.CENTER);
        mainPanel.add(rightPanel, BorderLayout.EAST);
        mainPanel.add(statusLabel, BorderLayout.SOUTH);
    }

    private void doLogin() {
        String username = loginUsernameField.getText().trim();
        String password = new String(loginPasswordField.getPassword());

        if (username.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Preencha todos os campos");
            return;
        }

        try {
            User user = chatService.login(username, password);
            if (user != null) {
                currentUser = user;
                showMainPanel();
            } else {
                JOptionPane.showMessageDialog(this, "Usuario ou senha invalidos");
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Erro ao fazer login: " + e.getMessage());
        }
    }

    private void doRegister() {
        String username = loginUsernameField.getText().trim();
        String password = new String(loginPasswordField.getPassword());

        if (username.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Preencha todos os campos");
            return;
        }

        try {
            User user = chatService.register(username, password);
            if (user != null) {
                JOptionPane.showMessageDialog(this, "Cadastro realizado com sucesso! Faca login.");
                loginPasswordField.setText("");
            } else {
                JOptionPane.showMessageDialog(this, "Erro ao cadastrar. Usuario ja existe?");
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Erro ao cadastrar: " + e.getMessage());
        }
    }

    private void showMainPanel() {
        remove(loginPanel);
        add(mainPanel);
        setTitle("Chat RMI - " + currentUser.getUsername());
        revalidate();
        repaint();
        loadUserGroups();
        startMessagePolling();
    }

    private void loadUserGroups() {
        try {
            groupListModel.clear();
            List<Group> groups = chatService.listUserGroups(currentUser.getId());
            for (Group group : groups) {
                groupListModel.addElement(group);
            }
        } catch (Exception e) {
            statusLabel.setText("Erro ao carregar grupos: " + e.getMessage());
        }
    }

    private void selectGroup(Group group) {
        if (group == null) return;
        currentGroup = group;
        lastMessageIndex = 0;
        groupInfoLabel.setText("Grupo: " + group.getName());
        loadGroupMembers();
        loadMessages();
    }

    private void loadGroupMembers() {
        if (currentGroup == null) return;
        try {
            memberListModel.clear();
            List<GroupMember> members = chatService.listGroupMembers(currentGroup.getId());
            for (GroupMember member : members) {
                memberListModel.addElement(member);
            }
        } catch (Exception e) {
            statusLabel.setText("Erro ao carregar membros: " + e.getMessage());
        }
    }

    private void loadMessages() {
        if (currentGroup == null) return;
        try {
            List<Message> messages = chatService.getMessages(currentGroup.getId());
            chatArea.setText("");
            for (Message msg : messages) {
                chatArea.append(msg.toString() + "\n");
            }
            lastMessageIndex = messages.size();
            chatArea.setCaretPosition(chatArea.getDocument().getLength());
        } catch (Exception e) {
            statusLabel.setText("Erro ao carregar mensagens: " + e.getMessage());
        }
    }

    private void startMessagePolling() {
        messageTimer = new Timer(2000, e -> pollNewMessages());
        messageTimer.start();
    }

    private void pollNewMessages() {
        if (currentGroup == null) return;
        try {
            List<Message> newMessages = chatService.getMessagesSince(currentGroup.getId(), lastMessageIndex);
            for (Message msg : newMessages) {
                chatArea.append(msg.toString() + "\n");
            }
            if (!newMessages.isEmpty()) {
                lastMessageIndex += newMessages.size();
                chatArea.setCaretPosition(chatArea.getDocument().getLength());
            }
        } catch (Exception e) {
            // Ignora erros de polling
        }
    }

    private void sendMessage() {
        if (currentGroup == null) {
            JOptionPane.showMessageDialog(this, "Selecione um grupo primeiro");
            return;
        }

        String content = messageField.getText().trim();
        if (content.isEmpty()) return;

        try {
            boolean sent = chatService.sendMessage(currentGroup.getId(), currentUser.getId(), content);
            if (sent) {
                messageField.setText("");
            } else {
                JOptionPane.showMessageDialog(this, "Erro ao enviar mensagem");
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Erro ao enviar mensagem: " + e.getMessage());
        }
    }

    private void createGroup() {
        String groupName = JOptionPane.showInputDialog(this, "Nome do grupo:");
        if (groupName == null || groupName.trim().isEmpty()) return;

        try {
            Group group = chatService.createGroup(groupName.trim(), currentUser.getId());
            if (group != null) {
                groupListModel.addElement(group);
                groupList.setSelectedValue(group, true);
                statusLabel.setText("Grupo criado com sucesso");
            } else {
                JOptionPane.showMessageDialog(this, "Erro ao criar grupo");
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Erro ao criar grupo: " + e.getMessage());
        }
    }

    private void joinGroup() {
        try {
            List<Group> allGroups = chatService.listAllGroups();
            if (allGroups.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Nenhum grupo disponivel");
                return;
            }

            Group[] groupArray = allGroups.toArray(new Group[0]);
            Group selected = (Group) JOptionPane.showInputDialog(
                this,
                "Selecione um grupo para entrar:",
                "Entrar em Grupo",
                JOptionPane.QUESTION_MESSAGE,
                null,
                groupArray,
                groupArray[0]
            );

            if (selected != null) {
                boolean joined = chatService.joinGroup(selected.getId(), currentUser.getId());
                if (joined) {
                    loadUserGroups();
                    statusLabel.setText("Voce entrou no grupo: " + selected.getName());
                } else {
                    JOptionPane.showMessageDialog(this, "Voce ja e membro deste grupo");
                }
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Erro ao entrar no grupo: " + e.getMessage());
        }
    }

    private void leaveGroup() {
        if (currentGroup == null) {
            JOptionPane.showMessageDialog(this, "Selecione um grupo primeiro");
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(
            this,
            "Deseja sair do grupo " + currentGroup.getName() + "?",
            "Confirmar",
            JOptionPane.YES_NO_OPTION
        );

        if (confirm == JOptionPane.YES_OPTION) {
            try {
                boolean left = chatService.leaveGroup(currentGroup.getId(), currentUser.getId());
                if (left) {
                    currentGroup = null;
                    chatArea.setText("");
                    memberListModel.clear();
                    groupInfoLabel.setText("Selecione um grupo");
                    loadUserGroups();
                    statusLabel.setText("Voce saiu do grupo");
                } else {
                    JOptionPane.showMessageDialog(this, "Nao foi possivel sair do grupo. Voce e o admin?");
                }
            } catch (Exception e) {
                JOptionPane.showMessageDialog(this, "Erro ao sair do grupo: " + e.getMessage());
            }
        }
    }

    private void promoteMember() {
        if (currentGroup == null) return;
        GroupMember selected = memberList.getSelectedValue();
        if (selected == null) {
            JOptionPane.showMessageDialog(this, "Selecione um membro");
            return;
        }

        try {
            boolean promoted = chatService.promoteMember(
                currentGroup.getId(),
                selected.getUserId(),
                currentUser.getId()
            );
            if (promoted) {
                loadGroupMembers();
                statusLabel.setText("Membro promovido a moderador");
            } else {
                JOptionPane.showMessageDialog(this, "Nao foi possivel promover. Verifique suas permissoes.");
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Erro ao promover: " + e.getMessage());
        }
    }

    private void demoteMember() {
        if (currentGroup == null) return;
        GroupMember selected = memberList.getSelectedValue();
        if (selected == null) {
            JOptionPane.showMessageDialog(this, "Selecione um membro");
            return;
        }

        try {
            boolean demoted = chatService.demoteMember(
                currentGroup.getId(),
                selected.getUserId(),
                currentUser.getId()
            );
            if (demoted) {
                loadGroupMembers();
                statusLabel.setText("Membro rebaixado a membro comum");
            } else {
                JOptionPane.showMessageDialog(this, "Nao foi possivel rebaixar. Verifique suas permissoes.");
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Erro ao rebaixar: " + e.getMessage());
        }
    }

    private void removeMember() {
        if (currentGroup == null) return;
        GroupMember selected = memberList.getSelectedValue();
        if (selected == null) {
            JOptionPane.showMessageDialog(this, "Selecione um membro");
            return;
        }

        if (selected.getUserId() == currentUser.getId()) {
            JOptionPane.showMessageDialog(this, "Use 'Sair do Grupo' para remover a si mesmo");
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(
            this,
            "Remover " + selected.getUsername() + " do grupo?",
            "Confirmar",
            JOptionPane.YES_NO_OPTION
        );

        if (confirm == JOptionPane.YES_OPTION) {
            try {
                boolean removed = chatService.removeMember(
                    currentGroup.getId(),
                    selected.getUserId(),
                    currentUser.getId()
                );
                if (removed) {
                    loadGroupMembers();
                    statusLabel.setText("Membro removido do grupo");
                } else {
                    JOptionPane.showMessageDialog(this, "Nao foi possivel remover. Verifique suas permissoes.");
                }
            } catch (Exception e) {
                JOptionPane.showMessageDialog(this, "Erro ao remover: " + e.getMessage());
            }
        }
    }

    private void deleteGroup() {
        if (currentGroup == null) return;

        int confirm = JOptionPane.showConfirmDialog(
            this,
            "Tem certeza que deseja APAGAR o grupo " + currentGroup.getName() + "?\nEsta acao nao pode ser desfeita!",
            "Confirmar Exclusao",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.WARNING_MESSAGE
        );

        if (confirm == JOptionPane.YES_OPTION) {
            try {
                boolean deleted = chatService.deleteGroup(currentGroup.getId(), currentUser.getId());
                if (deleted) {
                    currentGroup = null;
                    chatArea.setText("");
                    memberListModel.clear();
                    groupInfoLabel.setText("Selecione um grupo");
                    loadUserGroups();
                    statusLabel.setText("Grupo apagado com sucesso");
                } else {
                    JOptionPane.showMessageDialog(this, "Nao foi possivel apagar. Apenas o admin pode apagar o grupo.");
                }
            } catch (Exception e) {
                JOptionPane.showMessageDialog(this, "Erro ao apagar grupo: " + e.getMessage());
            }
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception e) {
                // Usa look and feel padrao
            }
            new ChatClient();
        });
    }
}
