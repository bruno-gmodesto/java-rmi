package org.utfpr.rmi;

import org.utfpr.model.*;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

/**
 * ===================================================================================
 * CHATSERVICE - INTERFACE REMOTA RMI
 * ===================================================================================
 *
 * Esta interface define o CONTRATO entre cliente e servidor no sistema RMI.
 * É o ponto central da arquitetura RMI - tanto cliente quanto servidor conhecem
 * esta interface, mas apenas o servidor implementa os métodos.
 *
 * CONCEITOS RMI IMPORTANTES:
 *
 * 1. EXTENDS REMOTE:
 *    - Obrigatório para interfaces RMI
 *    - Marca a interface como "remotamente acessível"
 *    - Permite que o RMI gere stubs e skeletons automaticamente
 *
 * 2. THROWS REMOTEEXCEPTION:
 *    - Todos os métodos DEVEM declarar throws RemoteException
 *    - Representa falhas de comunicação de rede (timeout, desconexão, etc.)
 *    - O cliente deve sempre tratar esta exceção
 *
 * 3. PARÂMETROS E RETORNOS:
 *    - Devem ser tipos primitivos OU implementar Serializable
 *    - User, Group, Message, GroupMember, Role são todos Serializable
 *    - Objetos são COPIADOS (serialização) ao atravessar a rede
 *    - Alterações no cliente NÃO afetam o objeto no servidor (e vice-versa)
 *
 * FLUXO DE UMA CHAMADA REMOTA:
 *
 *   Cliente                      Rede                       Servidor
 *      │                          │                            │
 *      │  chatService.login()     │                            │
 *      │  ───────────────────────►│                            │
 *      │                          │  [Serializa parâmetros]    │
 *      │                          │  ─────────────────────────►│
 *      │                          │                            │  Executa login()
 *      │                          │                            │  no ChatServiceImpl
 *      │                          │  [Serializa retorno]       │
 *      │                          │◄─────────────────────────  │
 *      │◄─────────────────────────│                            │
 *      │  Recebe User             │                            │
 *
 * ORGANIZAÇÃO DOS MÉTODOS:
 *
 * 1. AUTENTICAÇÃO - Gerenciamento de usuários (login/registro)
 * 2. GRUPOS - CRUD de grupos de chat
 * 3. MEMBROS - Gerenciamento de participantes e permissões
 * 4. MENSAGENS - Envio e recebimento de mensagens
 */
public interface ChatService extends Remote {

    // ===================================================================================
    // AUTENTICAÇÃO
    // ===================================================================================
    // Métodos para gerenciar contas de usuário no sistema.
    // Estes são os primeiros métodos chamados por um cliente ao conectar.

    /**
     * Registra um novo usuário no sistema.
     *
     * FLUXO DE DADOS:
     * 1. Cliente envia username e password (Strings serializadas)
     * 2. Servidor recebe e chama DatabaseManager.registerUser()
     * 3. INSERT no banco de dados MySQL (tabela users)
     * 4. Servidor cria objeto User com o ID gerado
     * 5. User é serializado e enviado de volta ao cliente
     *
     * @param username Nome de usuário único (verificado pelo banco via UNIQUE constraint)
     * @param password Senha do usuário (armazenada em texto plano - não seguro para produção)
     * @return User objeto contendo id, username e password, ou null se falhar
     * @throws RemoteException Se houver falha de comunicação de rede
     */
    User register(String username, String password) throws RemoteException;

    /**
     * Autentica um usuário existente no sistema.
     *
     * FLUXO DE DADOS:
     * 1. Cliente envia credenciais (username, password)
     * 2. Servidor consulta banco: SELECT WHERE username=? AND password=?
     * 3. Se encontrado, cria e retorna objeto User
     * 4. Se não encontrado, retorna null
     *
     * IMPORTANTE: O objeto User retornado é usado pelo cliente para:
     * - Identificar o usuário em todas as operações subsequentes
     * - Obter o userId para chamadas como sendMessage(), joinGroup(), etc.
     *
     * @param username Nome de usuário
     * @param password Senha do usuário
     * @return User se credenciais válidas, null caso contrário
     * @throws RemoteException Se houver falha de comunicação de rede
     */
    User login(String username, String password) throws RemoteException;

    // ===================================================================================
    // GRUPOS
    // ===================================================================================
    // Métodos para criar, deletar e listar grupos de chat.
    // Grupos são a unidade organizacional principal do sistema.

    /**
     * Cria um novo grupo de chat.
     *
     * FLUXO DE DADOS:
     * 1. Cliente envia nome do grupo e ID do usuário criador
     * 2. Servidor insere na tabela groups_chat (name, admin_id)
     * 3. Servidor insere na tabela group_members (group_id, user_id, role='ADMIN')
     * 4. Servidor inicializa lista de mensagens vazia em memória (groupMessages)
     * 5. Retorna objeto Group com ID gerado
     *
     * O criador automaticamente se torna ADMIN do grupo com todos os privilégios.
     *
     * @param groupName Nome do grupo (não precisa ser único)
     * @param adminUserId ID do usuário que está criando o grupo
     * @return Group objeto criado, ou null se falhar
     * @throws RemoteException Se houver falha de comunicação de rede
     */
    Group createGroup(String groupName, int adminUserId) throws RemoteException;

    /**
     * Deleta um grupo existente.
     *
     * FLUXO DE DADOS:
     * 1. Cliente envia groupId e userId (quem está solicitando)
     * 2. Servidor verifica se o grupo existe
     * 3. Servidor verifica se userId tem role ADMIN no grupo
     * 4. Se ADMIN: DELETE FROM groups_chat (CASCADE deleta group_members)
     * 5. Remove mensagens da memória (groupMessages.remove())
     *
     * PERMISSÕES: Apenas ADMIN pode deletar o grupo.
     *
     * @param groupId ID do grupo a ser deletado
     * @param userId ID do usuário solicitante (deve ser ADMIN)
     * @return true se deletado com sucesso, false se sem permissão ou erro
     * @throws RemoteException Se houver falha de comunicação de rede
     */
    boolean deleteGroup(int groupId, int userId) throws RemoteException;

    /**
     * Lista todos os grupos existentes no sistema.
     *
     * FLUXO DE DADOS:
     * 1. Cliente solicita lista
     * 2. Servidor executa SELECT * FROM groups_chat
     * 3. Cria List<Group> com todos os resultados
     * 4. Lista é serializada e enviada ao cliente
     *
     * Usado para exibir grupos disponíveis para o usuário entrar.
     *
     * @return Lista de todos os grupos, lista vazia se nenhum existir
     * @throws RemoteException Se houver falha de comunicação de rede
     */
    List<Group> listAllGroups() throws RemoteException;

    /**
     * Lista apenas os grupos dos quais o usuário é membro.
     *
     * FLUXO DE DADOS:
     * 1. Cliente envia userId
     * 2. Servidor faz JOIN entre groups_chat e group_members
     * 3. Filtra por user_id = userId
     * 4. Retorna lista de grupos onde o usuário participa
     *
     * Usado para exibir "Meus Grupos" no cliente.
     *
     * @param userId ID do usuário
     * @return Lista de grupos do usuário, lista vazia se não participar de nenhum
     * @throws RemoteException Se houver falha de comunicação de rede
     */
    List<Group> listUserGroups(int userId) throws RemoteException;

    // ===================================================================================
    // MEMBROS DO GRUPO
    // ===================================================================================
    // Métodos para gerenciar participação e permissões em grupos.
    // Implementa sistema de hierarquia: ADMIN > MODERADOR > MEMBRO

    /**
     * Adiciona usuário a um grupo como MEMBRO.
     *
     * FLUXO DE DADOS:
     * 1. Cliente envia groupId e userId
     * 2. Servidor verifica se usuário já é membro (evita duplicação)
     * 3. Se não for membro: INSERT INTO group_members com role='MEMBRO'
     *
     * Novos membros sempre entram com role MEMBRO (menor privilégio).
     *
     * @param groupId ID do grupo para entrar
     * @param userId ID do usuário que quer entrar
     * @return true se entrou com sucesso, false se já era membro ou erro
     * @throws RemoteException Se houver falha de comunicação de rede
     */
    boolean joinGroup(int groupId, int userId) throws RemoteException;

    /**
     * Remove o próprio usuário de um grupo (sair voluntariamente).
     *
     * FLUXO DE DADOS:
     * 1. Cliente envia groupId e userId
     * 2. Servidor verifica role do usuário no grupo
     * 3. Se for ADMIN: operação NEGADA (admin não pode sair)
     * 4. Se for MEMBRO ou MODERADOR: DELETE FROM group_members
     *
     * RESTRIÇÃO: ADMIN não pode sair do grupo - deve deletar ou transferir admin.
     *
     * @param groupId ID do grupo para sair
     * @param userId ID do usuário que quer sair
     * @return true se saiu com sucesso, false se for admin ou erro
     * @throws RemoteException Se houver falha de comunicação de rede
     */
    boolean leaveGroup(int groupId, int userId) throws RemoteException;

    /**
     * Remove outro usuário do grupo (expulsão).
     *
     * FLUXO DE DADOS:
     * 1. Cliente envia groupId, userIdToRemove, requestingUserId
     * 2. Servidor busca role de ambos os usuários
     * 3. Validações de permissão:
     *    - ADMIN pode remover qualquer um (exceto a si mesmo)
     *    - MODERADOR pode remover apenas MEMBRO
     *    - MEMBRO não pode remover ninguém
     *    - Ninguém pode remover o ADMIN
     * 4. Se permitido: DELETE FROM group_members
     *
     * HIERARQUIA DE PERMISSÕES:
     * ADMIN ──► pode remover ──► MODERADOR, MEMBRO
     * MODERADOR ──► pode remover ──► MEMBRO
     * MEMBRO ──► não pode remover ninguém
     *
     * @param groupId ID do grupo
     * @param userIdToRemove ID do usuário a ser removido
     * @param requestingUserId ID do usuário que está solicitando a remoção
     * @return true se removido, false se sem permissão ou erro
     * @throws RemoteException Se houver falha de comunicação de rede
     */
    boolean removeMember(int groupId, int userIdToRemove, int requestingUserId) throws RemoteException;

    /**
     * Promove um MEMBRO para MODERADOR.
     *
     * FLUXO DE DADOS:
     * 1. Cliente envia groupId, userIdToPromote, requestingUserId
     * 2. Servidor verifica se requestingUserId é ADMIN
     * 3. Servidor verifica se userIdToPromote é MEMBRO
     * 4. Se válido: UPDATE group_members SET role='MODERADOR'
     *
     * PERMISSÃO: Apenas ADMIN pode promover.
     * RESTRIÇÃO: Só pode promover MEMBRO → MODERADOR (não MODERADOR → ADMIN)
     *
     * @param groupId ID do grupo
     * @param userIdToPromote ID do membro a ser promovido
     * @param requestingUserId ID do admin solicitante
     * @return true se promovido, false se sem permissão ou erro
     * @throws RemoteException Se houver falha de comunicação de rede
     */
    boolean promoteMember(int groupId, int userIdToPromote, int requestingUserId) throws RemoteException;

    /**
     * Rebaixa um MODERADOR para MEMBRO.
     *
     * FLUXO DE DADOS:
     * 1. Cliente envia groupId, userIdToDemote, requestingUserId
     * 2. Servidor verifica se requestingUserId é ADMIN
     * 3. Servidor verifica se userIdToDemote é MODERADOR
     * 4. Se válido: UPDATE group_members SET role='MEMBRO'
     *
     * PERMISSÃO: Apenas ADMIN pode rebaixar.
     * RESTRIÇÃO: Só pode rebaixar MODERADOR → MEMBRO
     *
     * @param groupId ID do grupo
     * @param userIdToDemote ID do moderador a ser rebaixado
     * @param requestingUserId ID do admin solicitante
     * @return true se rebaixado, false se sem permissão ou erro
     * @throws RemoteException Se houver falha de comunicação de rede
     */
    boolean demoteMember(int groupId, int userIdToDemote, int requestingUserId) throws RemoteException;

    /**
     * Lista todos os membros de um grupo com seus roles.
     *
     * FLUXO DE DADOS:
     * 1. Cliente envia groupId
     * 2. Servidor faz JOIN entre group_members e users
     * 3. Cria List<GroupMember> com id, groupId, userId, username, role
     * 4. Lista serializada e enviada ao cliente
     *
     * Usado para exibir a lista de participantes no painel de membros.
     *
     * @param groupId ID do grupo
     * @return Lista de GroupMember com informações de cada participante
     * @throws RemoteException Se houver falha de comunicação de rede
     */
    List<GroupMember> listGroupMembers(int groupId) throws RemoteException;

    /**
     * Obtém o role de um usuário específico em um grupo.
     *
     * FLUXO DE DADOS:
     * 1. Cliente envia groupId e userId
     * 2. Servidor consulta: SELECT role FROM group_members WHERE ...
     * 3. Retorna enum Role (ADMIN, MODERADOR, MEMBRO) ou null
     *
     * Usado para verificar permissões antes de exibir botões de ação.
     *
     * @param groupId ID do grupo
     * @param userId ID do usuário
     * @return Role do usuário (ADMIN/MODERADOR/MEMBRO), null se não for membro
     * @throws RemoteException Se houver falha de comunicação de rede
     */
    Role getUserRoleInGroup(int groupId, int userId) throws RemoteException;

    // ===================================================================================
    // MENSAGENS
    // ===================================================================================
    // Métodos para envio e recebimento de mensagens.
    // IMPORTANTE: Mensagens são armazenadas apenas em MEMÓRIA (não persistidas no banco).
    // Reiniciar o servidor apaga todas as mensagens!

    /**
     * Envia uma mensagem para um grupo.
     *
     * FLUXO DE DADOS:
     * 1. Cliente envia groupId, userId, content (texto da mensagem)
     * 2. Servidor verifica se userId é membro do grupo
     * 3. Servidor busca username do userId para incluir na mensagem
     * 4. Cria objeto Message com timestamp atual
     * 5. Adiciona à lista em memória: groupMessages.get(groupId).add(message)
     *
     * ARMAZENAMENTO: Mensagens ficam em ConcurrentHashMap<Integer, List<Message>>
     * - Chave: groupId
     * - Valor: Lista ordenada de mensagens (ordem de chegada)
     *
     * NOTA: Mensagens NÃO são salvas no banco de dados!
     *
     * @param groupId ID do grupo destino
     * @param userId ID do usuário remetente
     * @param content Texto da mensagem
     * @return true se enviada, false se não for membro ou erro
     * @throws RemoteException Se houver falha de comunicação de rede
     */
    boolean sendMessage(int groupId, int userId, String content) throws RemoteException;

    /**
     * Obtém todas as mensagens de um grupo.
     *
     * FLUXO DE DADOS:
     * 1. Cliente envia groupId
     * 2. Servidor busca lista em memória: groupMessages.get(groupId)
     * 3. Cria cópia da lista (new ArrayList<>(messages))
     * 4. Lista de Message é serializada e enviada
     *
     * Usado quando o cliente seleciona um grupo para carregar histórico.
     *
     * @param groupId ID do grupo
     * @return Lista de todas as mensagens, lista vazia se nenhuma mensagem
     * @throws RemoteException Se houver falha de comunicação de rede
     */
    List<Message> getMessages(int groupId) throws RemoteException;

    /**
     * Obtém apenas mensagens novas desde um índice específico.
     *
     * FLUXO DE DADOS:
     * 1. Cliente envia groupId e lastMessageIndex (última posição conhecida)
     * 2. Servidor busca lista: groupMessages.get(groupId)
     * 3. Retorna subList(lastMessageIndex, size) - apenas mensagens novas
     * 4. Cliente atualiza seu lastMessageIndex para a nova posição
     *
     * MECANISMO DE POLLING:
     * - Cliente mantém um timer que chama este método a cada 2 segundos
     * - lastMessageIndex começa em 0
     * - Após receber N mensagens, lastMessageIndex = N
     * - Próxima chamada retorna apenas mensagens com índice >= N
     *
     * EXEMPLO:
     *   Servidor tem mensagens: [M0, M1, M2, M3, M4]
     *   Cliente chama getMessagesSince(groupId, 2)
     *   Retorna: [M2, M3, M4] (índices 2, 3, 4)
     *   Cliente atualiza lastMessageIndex = 5
     *   Próxima chamada retorna lista vazia (nada novo)
     *
     * @param groupId ID do grupo
     * @param lastMessageIndex Índice da última mensagem já recebida pelo cliente
     * @return Lista de mensagens novas, lista vazia se não houver novas
     * @throws RemoteException Se houver falha de comunicação de rede
     */
    List<Message> getMessagesSince(int groupId, int lastMessageIndex) throws RemoteException;
}
