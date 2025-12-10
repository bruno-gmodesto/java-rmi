package org.utfpr.server;

import org.utfpr.rmi.ChatService;
import org.utfpr.rmi.ChatServiceImpl;

import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;

/**
 * FLUXO DE EXECUÇÃO:
 * 1. Cria conexão com o banco de dados MySQL (DatabaseManager)
 * 2. Instancia o serviço RMI (ChatServiceImpl) que será acessado remotamente
 * 3. Cria o RMI Registry na porta 1099
 * 4. Registra o serviço no Registry com o nome "ChatService"
 * 5. Aguarda conexões de clientes indefinidamente
 *
 * ARQUITETURA RMI:
 * - O RMI Registry funciona como um "catálogo" onde serviços são registrados
 * - Clientes consultam o Registry para obter referências (stubs) para os serviços
 * - A comunicação cliente-servidor acontece via TCP/IP de forma transparente
 */
public class ChatServer {

    public static final String SERVICE_NAME = "ChatService";

    public static final int PORT = 1099;


    public static void main(String[] args) {
        try {
            System.out.println("Iniciando servidor de chat RMI...");

            DatabaseManager db = new DatabaseManager();


            // - super() (UnicastRemoteObject) disponibiliza para acesso remoto
            // - recebe porta dinamica
            // - groupMessages é inicializado como hash map concorrente para armazenar mensagens
            ChatService chatService = new ChatServiceImpl(db); // referencia banco de dados para fazer as operações necessárias

            // o registry mostra um catalogo dos metodos
            // inicia um registry na porta 1099
            // apenas 1 registry por porta
            Registry registry = LocateRegistry.createRegistry(PORT);

            // rebind() faz com que o nome do serviço se acople com o objeto
            // Quando um cliente faz registry.lookup("ChatService"):
            // - O Registry retorna um "stub" (proxy) do chatService
            // - O stub permite chamadas remotas como se fossem locais
            // - Internamente, o stub serializa parâmetros e envia via rede
            registry.rebind(SERVICE_NAME, chatService);

            System.out.println("========================================");
            System.out.println("Servidor RMI iniciado com sucesso!");
            System.out.println("Servico: " + SERVICE_NAME);
            System.out.println("Porta: " + PORT);
            System.out.println("========================================");
            System.out.println("Aguardando conexoes...");

            // mesmo que o terminal seja fechado de maneira indevida com kill faz um shutdown seguro
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                System.out.println("\nEncerrando servidor...");
                // Fecha a conexão JDBC com o MySQL
                db.close();
                // Neste ponto: recursos liberados, servidor encerrado limpo
            }));

        } catch (Exception e) {
            System.err.println("Erro ao iniciar servidor: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
