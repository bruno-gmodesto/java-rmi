package org.utfpr.server;

import org.utfpr.rmi.ChatService;
import org.utfpr.rmi.ChatServiceImpl;

import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;

public class ChatServer {

    public static final String SERVICE_NAME = "ChatService";
    public static final int PORT = 1099;

    public static void main(String[] args) {
        try {
            System.out.println("Iniciando servidor de chat RMI...");

            DatabaseManager db = new DatabaseManager();

            ChatService chatService = new ChatServiceImpl(db);

            Registry registry = LocateRegistry.createRegistry(PORT);
            registry.rebind(SERVICE_NAME, chatService);

            System.out.println("========================================");
            System.out.println("Servidor RMI iniciado com sucesso!");
            System.out.println("Servico: " + SERVICE_NAME);
            System.out.println("Porta: " + PORT);
            System.out.println("========================================");
            System.out.println("Aguardando conexoes...");

            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                System.out.println("\nEncerrando servidor...");
                db.close();
            }));

        } catch (Exception e) {
            System.err.println("Erro ao iniciar servidor: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
