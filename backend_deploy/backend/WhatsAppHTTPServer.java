package DAY6;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;

/**
 * Main HTTP Server for WhatsApp Clone - Using MongoDB
 * 
 * Endpoints:
 * - POST /api/login - User login
 * - POST /api/logout - User logout
 * - GET /api/users - Get all users
 * - GET /api/chats?userPhone=xxx - Get user's chats
 * - POST /api/chats - Create a new chat
 * - GET /api/messages?chatId=xxx - Get messages for a chat
 * - POST /api/messages - Send a message
 */
public class WhatsAppHTTPServer {
    private final int port;
    private HttpServer server;
    private ChatAPIHandler apiHandler;
    
    public WhatsAppHTTPServer() throws IOException {
        port = resolvePort();
        server = HttpServer.create(new InetSocketAddress(port), 0);
        apiHandler = new ChatAPIHandler();
        
        // Register endpoints
        server.createContext("/api/login", apiHandler.createLoginHandler());
        server.createContext("/api/logout", apiHandler.createLogoutHandler());
        server.createContext("/api/register", apiHandler.createRegisterHandler());
        server.createContext("/api/users", apiHandler.createUsersHandler());
        server.createContext("/api/chats", apiHandler.createChatHandler());
        server.createContext("/api/messages", apiHandler.createMessageHandler());
        server.createContext("/api/check-session", apiHandler.createCheckSessionHandler());
        server.createContext("/api/contacts", apiHandler.createContactsHandler());
        server.createContext("/api/groups", apiHandler.createGroupHandler());
        
        // Health check endpoint
        server.createContext("/api/health", exchange -> {
            exchange.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            String response = "{\"status\":\"healthy\",\"database\":\"MongoDB\",\"port\":" + port + "}";
            byte[] bytes = response.getBytes();
            exchange.sendResponseHeaders(200, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.getResponseBody().close();
        });
        
        server.setExecutor(null);
    }
    
    public void start() {
        server.start();
        System.out.println("======================================");
        System.out.println("  WhatsApp Server (MongoDB) Started!");
        System.out.println("======================================");
        System.out.println("Port: " + port);
        System.out.println("Database: MongoDB (localhost:27017)");
        System.out.println("");
        System.out.println("API Endpoints:");
        System.out.println("  POST /api/login    - User login");
        System.out.println("  POST /api/logout   - User logout");
        System.out.println("  POST /api/register - Register new user");
        System.out.println("  GET  /api/users    - List all users");
        System.out.println("  GET  /api/chats    - Get user chats");
        System.out.println("  POST /api/chats    - Create chat");
        System.out.println("  GET  /api/messages - Get messages");
        System.out.println("  POST /api/messages - Send message");
        System.out.println("  GET  /api/health   - Health check");
        System.out.println("======================================");
        System.out.println("Press Ctrl+C to stop the server");
    }
    
    public void stop() {
        if (server != null) {
            server.stop(0);
            System.out.println("Server stopped.");
        }
    }
    
    public static void main(String[] args) {
        try {
            WhatsAppHTTPServer httpServer = new WhatsAppHTTPServer();
            httpServer.start();
            
            // Add shutdown hook
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                System.out.println("\nShutting down...");
                httpServer.stop();
            }));
            
            // Keep server running
            Thread.currentThread().join();
        } catch (IOException e) {
            System.err.println("Failed to start server: " + e.getMessage());
            e.printStackTrace();
        } catch (InterruptedException e) {
            System.out.println("Server interrupted.");
        }
    }

    private int resolvePort() {
        String envPort = System.getenv("HTTP_PORT");
        if (envPort == null || envPort.isBlank()) {
            envPort = System.getenv("PORT");
        }
        try {
            return envPort != null ? Integer.parseInt(envPort) : 8080;
        } catch (NumberFormatException ex) {
            return 8080;
        }
    }
}
