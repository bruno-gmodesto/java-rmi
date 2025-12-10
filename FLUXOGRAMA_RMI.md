# Fluxograma do Sistema RMI - Chat Application

## Arquitetura Geral

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                              CLIENTE (ChatClient.java)                       │
│                                                                             │
│  ┌─────────────┐    ┌─────────────┐    ┌─────────────┐                     │
│  │   Login     │    │   Grupos    │    │   Chat      │                     │
│  │   Panel     │    │   Panel     │    │   Panel     │                     │
│  └─────────────┘    └─────────────┘    └─────────────┘                     │
│         │                  │                  │                             │
│         └──────────────────┴──────────────────┘                             │
│                            │                                                │
│                   ┌────────▼────────┐                                       │
│                   │  ChatService    │  (stub RMI)                           │
│                   │  lookup()       │                                       │
│                   └────────┬────────┘                                       │
└────────────────────────────┼────────────────────────────────────────────────┘
                             │
                             │ Chamadas RMI (TCP/IP)
                             │ Porta: 1099
                             ▼
┌─────────────────────────────────────────────────────────────────────────────┐
│                           RMI REGISTRY                                       │
│                                                                             │
│              ┌────────────────────────────────┐                             │
│              │  "ChatService" → ChatServiceImpl                             │
│              └────────────────────────────────┘                             │
└─────────────────────────────┬───────────────────────────────────────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────────────────────────┐
│                     SERVIDOR (ChatServer.java)                               │
│                                                                             │
│  ┌─────────────────────────────────────────────────────────────────────┐   │
│  │                    ChatServiceImpl.java                              │   │
│  │                 (extends UnicastRemoteObject)                        │   │
│  │                                                                      │   │
│  │   ┌──────────────────┐    ┌──────────────────┐                      │   │
│  │   │   Métodos RMI    │    │  groupMessages   │                      │   │
│  │   │   (interface)    │    │  (ConcurrentMap) │                      │   │
│  │   └────────┬─────────┘    └──────────────────┘                      │   │
│  │            │                        │                                │   │
│  │            │     Mensagens (RAM)    │                                │   │
│  │            └────────────────────────┘                                │   │
│  └────────────────────────┬────────────────────────────────────────────┘   │
│                           │                                                 │
│              ┌────────────▼────────────┐                                   │
│              │   DatabaseManager.java   │                                   │
│              │        (JDBC)            │                                   │
│              └────────────┬─────────────┘                                   │
└───────────────────────────┼─────────────────────────────────────────────────┘
                            │
                            │ JDBC Connection
                            │ jdbc:mysql://localhost:3306/chat_rmi
                            ▼
┌─────────────────────────────────────────────────────────────────────────────┐
│                         MYSQL DATABASE                                       │
│                                                                             │
│   ┌───────────────┐   ┌───────────────┐   ┌───────────────────────┐        │
│   │    users      │   │  groups_chat  │   │    group_members      │        │
│   │───────────────│   │───────────────│   │───────────────────────│        │
│   │ id (PK)       │   │ id (PK)       │   │ id (PK)               │        │
│   │ username      │◄──│ admin_id (FK) │   │ group_id (FK)─────────│───►    │
│   │ password      │   │ name          │   │ user_id (FK)──────────│───►    │
│   └───────────────┘   └───────────────┘   │ role (ENUM)           │        │
│                                           └───────────────────────┘        │
└─────────────────────────────────────────────────────────────────────────────┘
```

---

## Fluxo de Inicialização do Sistema

```
┌──────────────────────────────────────────────────────────────────────────┐
│                         INICIALIZAÇÃO DO SERVIDOR                         │
└──────────────────────────────────────────────────────────────────────────┘

     ┌─────────────────────┐
     │  ChatServer.main()  │
     └──────────┬──────────┘
                │
                ▼
     ┌─────────────────────────────┐
     │  new DatabaseManager()      │
     │  - Conecta ao MySQL         │
     │  - Cria tabelas se          │
     │    não existirem            │
     └──────────┬──────────────────┘
                │
                ▼
     ┌─────────────────────────────┐
     │  new ChatServiceImpl(db)    │
     │  - Inicializa groupMessages │
     │  - Exporta objeto remoto    │
     └──────────┬──────────────────┘
                │
                ▼
     ┌─────────────────────────────┐
     │  LocateRegistry.            │
     │  createRegistry(1099)       │
     └──────────┬──────────────────┘
                │
                ▼
     ┌─────────────────────────────┐
     │  registry.rebind(           │
     │    "ChatService",           │
     │    chatService)             │
     └──────────┬──────────────────┘
                │
                ▼
     ┌─────────────────────────────┐
     │  Servidor aguardando        │
     │  conexões RMI...            │
     └─────────────────────────────┘
```

---

## Fluxo de Conexão do Cliente

```
┌──────────────────────────────────────────────────────────────────────────┐
│                         INICIALIZAÇÃO DO CLIENTE                          │
└──────────────────────────────────────────────────────────────────────────┘

     ┌─────────────────────┐
     │  ChatClient.main()  │
     └──────────┬──────────┘
                │
                ▼
     ┌─────────────────────────────┐
     │  new ChatClient()           │
     │  - Cria janela Swing        │
     └──────────┬──────────────────┘
                │
                ▼
     ┌─────────────────────────────┐
     │  connectToServer()          │
     └──────────┬──────────────────┘
                │
                ▼
     ┌─────────────────────────────────────────────┐
     │  Registry registry = LocateRegistry.        │
     │      getRegistry("localhost", 1099)         │
     └──────────┬──────────────────────────────────┘
                │
                ▼
     ┌─────────────────────────────────────────────┐
     │  chatService = (ChatService)                │
     │      registry.lookup("ChatService")         │
     └──────────┬──────────────────────────────────┘
                │
                ▼
     ┌─────────────────────────────┐
     │  showLoginPanel()           │
     │  - Exibe tela de login      │
     └─────────────────────────────┘
```

---

## Fluxo de Autenticação

```
┌──────────────────────────────────────────────────────────────────────────┐
│                              LOGIN / REGISTRO                             │
└──────────────────────────────────────────────────────────────────────────┘

  CLIENTE                          SERVIDOR                    DATABASE
     │                                │                            │
     │  ══════ REGISTRO ══════        │                            │
     │                                │                            │
     │  register(user, pass)          │                            │
     │ ──────────────────────────────►│                            │
     │                                │  INSERT INTO users         │
     │                                │ ──────────────────────────►│
     │                                │                            │
     │                                │◄────────── id ─────────────│
     │                                │                            │
     │◄─────── User(id, user, pass) ──│                            │
     │                                │                            │
     │  ═══════ LOGIN ═══════         │                            │
     │                                │                            │
     │  login(user, pass)             │                            │
     │ ──────────────────────────────►│                            │
     │                                │  SELECT * FROM users       │
     │                                │  WHERE username=?          │
     │                                │  AND password=?            │
     │                                │ ──────────────────────────►│
     │                                │                            │
     │                                │◄──────── ResultSet ────────│
     │                                │                            │
     │◄─────── User ou null ──────────│                            │
     │                                │                            │
     ▼                                ▼                            ▼
```

---

## Fluxo de Criação de Grupo

```
┌──────────────────────────────────────────────────────────────────────────┐
│                           CRIAR GRUPO                                     │
└──────────────────────────────────────────────────────────────────────────┘

  CLIENTE                          SERVIDOR                    DATABASE
     │                                │                            │
     │  createGroup("Grupo1", 5)      │                            │
     │ ──────────────────────────────►│                            │
     │                                │                            │
     │                                │  INSERT INTO groups_chat   │
     │                                │  (name, admin_id)          │
     │                                │ ──────────────────────────►│
     │                                │                            │
     │                                │◄──────── groupId ──────────│
     │                                │                            │
     │                                │  INSERT INTO group_members │
     │                                │  (group_id, user_id,       │
     │                                │   role='ADMIN')            │
     │                                │ ──────────────────────────►│
     │                                │                            │
     │                                │  groupMessages.put(        │
     │                                │    groupId, new List)      │
     │                                │  [Memória]                 │
     │                                │                            │
     │◄─────── Group(id, name) ───────│                            │
     │                                │                            │
     ▼                                ▼                            ▼
```

---

## Fluxo de Envio de Mensagens

```
┌──────────────────────────────────────────────────────────────────────────┐
│                         ENVIAR MENSAGEM                                   │
└──────────────────────────────────────────────────────────────────────────┘

  CLIENTE                          SERVIDOR                    MEMÓRIA
     │                                │                            │
     │  sendMessage(groupId,          │                            │
     │              userId,           │                            │
     │              "Olá!")           │                            │
     │ ──────────────────────────────►│                            │
     │                                │                            │
     │                                │  isMemberOfGroup()?        │
     │                                │  [verifica no DB]          │
     │                                │                            │
     │                                │  Se membro válido:         │
     │                                │                            │
     │                                │  new Message(              │
     │                                │    groupId, userId,        │
     │                                │    username, content,      │
     │                                │    timestamp)              │
     │                                │                            │
     │                                │  groupMessages             │
     │                                │    .get(groupId)           │
     │                                │    .add(message)           │
     │                                │ ──────────────────────────►│
     │                                │                            │
     │◄─────────── true ──────────────│                            │
     │                                │                            │
     ▼                                ▼                            ▼
```

---

## Fluxo de Polling de Mensagens

```
┌──────────────────────────────────────────────────────────────────────────┐
│                    POLLING DE MENSAGENS (a cada 2s)                       │
└──────────────────────────────────────────────────────────────────────────┘

  CLIENTE                          SERVIDOR                    MEMÓRIA
     │                                │                            │
     │  Timer (2000ms)                │                            │
     │  ───────────────               │                            │
     │        │                       │                            │
     │        ▼                       │                            │
     │  getMessagesSince(             │                            │
     │    groupId,                    │                            │
     │    lastMessageIndex)           │                            │
     │ ──────────────────────────────►│                            │
     │                                │                            │
     │                                │  List<Message> msgs =      │
     │                                │    groupMessages           │
     │                                │    .get(groupId)           │
     │                                │ ◄──────────────────────────│
     │                                │                            │
     │                                │  return msgs.subList(      │
     │                                │    lastIndex,              │
     │                                │    msgs.size())            │
     │                                │                            │
     │◄───── List<Message> ───────────│                            │
     │                                │                            │
     │  Para cada mensagem:           │                            │
     │    chatArea.append(            │                            │
     │      msg.getFormattedMessage())│                            │
     │                                │                            │
     │  lastMessageIndex =            │                            │
     │    lastIndex + msgs.size()     │                            │
     │                                │                            │
     ▼                                ▼                            ▼
```

---

## Fluxo de Gerenciamento de Membros

```
┌──────────────────────────────────────────────────────────────────────────┐
│                    PROMOVER / REBAIXAR / REMOVER                          │
└──────────────────────────────────────────────────────────────────────────┘

  CLIENTE                          SERVIDOR                    DATABASE
     │                                │                            │
     │  ═══ PROMOVER MEMBRO ═══       │                            │
     │                                │                            │
     │  promoteMember(groupId,        │                            │
     │    userToPromote,              │                            │
     │    requestingUserId)           │                            │
     │ ──────────────────────────────►│                            │
     │                                │                            │
     │                                │  1. Verifica se quem       │
     │                                │     requisita é ADMIN      │
     │                                │                            │
     │                                │  2. Verifica se alvo       │
     │                                │     é MEMBRO               │
     │                                │                            │
     │                                │  UPDATE group_members      │
     │                                │  SET role='MODERADOR'      │
     │                                │  WHERE group_id=?          │
     │                                │  AND user_id=?             │
     │                                │ ──────────────────────────►│
     │                                │                            │
     │◄─────────── true ──────────────│                            │
     │                                │                            │
     │  ═══ REBAIXAR MEMBRO ═══       │                            │
     │                                │                            │
     │  demoteMember(...)             │                            │
     │ ──────────────────────────────►│                            │
     │                                │                            │
     │                                │  UPDATE SET role='MEMBRO'  │
     │                                │ ──────────────────────────►│
     │                                │                            │
     │◄─────────── true ──────────────│                            │
     │                                │                            │
     │  ═══ REMOVER MEMBRO ═══        │                            │
     │                                │                            │
     │  removeMember(...)             │                            │
     │ ──────────────────────────────►│                            │
     │                                │                            │
     │                                │  Verifica permissão:       │
     │                                │  - ADMIN remove qualquer   │
     │                                │  - MODERADOR só MEMBRO     │
     │                                │                            │
     │                                │  DELETE FROM group_members │
     │                                │ ──────────────────────────►│
     │                                │                            │
     │◄─────────── true ──────────────│                            │
     │                                │                            │
     ▼                                ▼                            ▼
```

---

## Hierarquia de Permissões (Roles)

```
┌──────────────────────────────────────────────────────────────────────────┐
│                         HIERARQUIA DE ROLES                               │
└──────────────────────────────────────────────────────────────────────────┘

                    ┌─────────────────┐
                    │      ADMIN      │
                    │─────────────────│
                    │ - Deletar grupo │
                    │ - Promover      │
                    │ - Rebaixar      │
                    │ - Remover todos │
                    │ - Enviar msg    │
                    └────────┬────────┘
                             │
                             │ pode promover/rebaixar
                             ▼
                    ┌─────────────────┐
                    │   MODERADOR     │
                    │─────────────────│
                    │ - Remover       │
                    │   apenas MEMBRO │
                    │ - Enviar msg    │
                    └────────┬────────┘
                             │
                             │ pode remover
                             ▼
                    ┌─────────────────┐
                    │     MEMBRO      │
                    │─────────────────│
                    │ - Enviar msg    │
                    │ - Sair do grupo │
                    └─────────────────┘
```

---

## Fluxo Completo de Dados

```
┌──────────────────────────────────────────────────────────────────────────┐
│                    FLUXO COMPLETO - SESSÃO DE CHAT                        │
└──────────────────────────────────────────────────────────────────────────┘

    USUÁRIO           CLIENTE              SERVIDOR            DATABASE
       │                 │                    │                    │
       │  Abre app       │                    │                    │
       │ ───────────────►│                    │                    │
       │                 │                    │                    │
       │                 │  lookup("ChatService")                  │
       │                 │ ──────────────────►│                    │
       │                 │◄─────── stub ──────│                    │
       │                 │                    │                    │
       │  Login          │                    │                    │
       │ ───────────────►│  login()           │                    │
       │                 │ ──────────────────►│  SELECT users      │
       │                 │                    │ ──────────────────►│
       │                 │                    │◄─────────────────  │
       │                 │◄───── User ────────│                    │
       │◄── Logado ──────│                    │                    │
       │                 │                    │                    │
       │                 │  listUserGroups()  │                    │
       │                 │ ──────────────────►│  SELECT groups     │
       │                 │                    │ ──────────────────►│
       │                 │◄── List<Group> ────│◄─────────────────  │
       │◄─ Mostra grupos │                    │                    │
       │                 │                    │                    │
       │  Seleciona      │                    │                    │
       │  grupo          │  listGroupMembers()│                    │
       │ ───────────────►│ ──────────────────►│  SELECT members    │
       │                 │                    │ ──────────────────►│
       │                 │◄─ List<Member> ────│◄─────────────────  │
       │                 │                    │                    │
       │                 │  getMessages()     │                    │
       │                 │ ──────────────────►│  [MEMÓRIA]         │
       │                 │◄─ List<Message> ───│                    │
       │◄─ Mostra chat ──│                    │                    │
       │                 │                    │                    │
       │  Envia "Oi"     │                    │                    │
       │ ───────────────►│  sendMessage()     │                    │
       │                 │ ──────────────────►│  [MEMÓRIA]         │
       │                 │◄───── true ────────│                    │
       │                 │                    │                    │
       │                 │  ┌─────────────────────┐                │
       │                 │  │ Timer (2s)          │                │
       │                 │  │ getMessagesSince()  │                │
       │                 │  │ Atualiza chat       │                │
       │                 │  └─────────────────────┘                │
       │                 │                    │                    │
       ▼                 ▼                    ▼                    ▼
```

---

## Objetos Serializados (Transferidos via RMI)

```
┌──────────────────────────────────────────────────────────────────────────┐
│                    OBJETOS SERIALIZABLE                                   │
└──────────────────────────────────────────────────────────────────────────┘

┌─────────────────────────┐     ┌─────────────────────────┐
│         User            │     │         Group           │
│─────────────────────────│     │─────────────────────────│
│ - id: int               │     │ - id: int               │
│ - username: String      │     │ - name: String          │
│ - password: String      │     │ - adminId: int          │
└─────────────────────────┘     └─────────────────────────┘

┌─────────────────────────┐     ┌─────────────────────────┐
│        Message          │     │      GroupMember        │
│─────────────────────────│     │─────────────────────────│
│ - groupId: int          │     │ - id: int               │
│ - userId: int           │     │ - groupId: int          │
│ - username: String      │     │ - userId: int           │
│ - content: String       │     │ - username: String      │
│ - timestamp: LocalDateTime    │ - role: Role            │
└─────────────────────────┘     └─────────────────────────┘

┌─────────────────────────┐
│      Role (Enum)        │
│─────────────────────────│
│ - ADMIN                 │
│ - MODERADOR             │
│ - MEMBRO                │
└─────────────────────────┘
```

---

## Resumo das Portas e Conexões

| Componente | Porta | Protocolo | Descrição |
|------------|-------|-----------|-----------|
| RMI Registry | 1099 | TCP | Registro de serviços RMI |
| MySQL | 3306 | TCP | Banco de dados |
| ChatService | Dinâmica | RMI/TCP | Serviço exportado |

---

## Armazenamento de Dados

| Dado | Local | Persistência |
|------|-------|--------------|
| Usuários | MySQL (users) | Persistente |
| Grupos | MySQL (groups_chat) | Persistente |
| Membros/Roles | MySQL (group_members) | Persistente |
| Mensagens | RAM (ConcurrentHashMap) | Volátil (perdido ao reiniciar) |
