package DAY6;

import com.sun.net.httpserver.*;
import java.net.InetSocketAddress;
import java.io.IOException;

/**
 * Simple WhatsApp Chat Server - No external dependencies
 * Uses in-memory storage for messages and chats
 */
public class SimpleChatServer {
    private static final int PORT = 8080;
    private HttpServer httpServer;
    private SimpleChatAPI api;
    
    public SimpleChatServer() {
        this.api = new SimpleChatAPI();
    }
    
    public void start() throws IOException {
        httpServer = HttpServer.create(new InetSocketAddress(PORT), 0);
        
        // Register API endpoints
        httpServer.createContext("/api/messages", api.createMessageHandler());
        httpServer.createContext("/api/chats", api.createChatHandler());
        httpServer.createContext("/api/users", api.createUsersHandler());
        httpServer.createContext("/api/health", createHealthHandler());
        
        httpServer.setExecutor(null);
        httpServer.start();
        
        System.out.println("╔════════════════════════════════════════════════════════╗");
        System.out.println("║     WhatsApp Chat Server Started Successfully!         ║");
        System.out.println("╠════════════════════════════════════════════════════════╣");
        System.out.println("║  Server running on: http://localhost:" + PORT + "              ║");
        System.out.println("╠════════════════════════════════════════════════════════╣");
        System.out.println("║  API Endpoints:                                        ║");
        System.out.println("║    POST /api/messages      - Send a message            ║");
        System.out.println("║    GET  /api/messages      - Get chat messages         ║");
        System.out.println("║    POST /api/chats         - Create a chat             ║");
        System.out.println("║    GET  /api/chats         - Get user chats            ║");
        System.out.println("║    GET  /api/users         - Get all users             ║");
        System.out.println("║    GET  /api/health        - Server health check       ║");
        System.out.println("╠════════════════════════════════════════════════════════╣");
        System.out.println("║  Default Users Ready to Chat:                          ║");
        System.out.println("║    • Chandramuhilan (9845631270)                       ║");
        System.out.println("║    • Anbu (824785125)                                  ║");
        System.out.println("║    • Charlie (9994781357)                              ║");
        System.out.println("╠════════════════════════════════════════════════════════╣");
        System.out.println("║  Press Ctrl+C to stop the server                       ║");
        System.out.println("╚════════════════════════════════════════════════════════╝");
    }
    
    private HttpHandler createHealthHandler() {
        return exchange -> {
            exchange.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            String response = "{\"status\":\"OK\",\"message\":\"WhatsApp Chat Server is running\",\"port\":" + PORT + "}";
            exchange.sendResponseHeaders(200, response.getBytes().length);
            exchange.getResponseBody().write(response.getBytes());
            exchange.getResponseBody().close();
        };
    }
    
    public void stop() {
        if (httpServer != null) {
            httpServer.stop(0);
            System.out.println("Server stopped.");
        }
    }
    
    public static void main(String[] args) {
        try {
            SimpleChatServer server = new SimpleChatServer();
            server.start();
            
            // Shutdown hook
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                System.out.println("\nShutting down server...");
                server.stop();
            }));
            
            // Keep running
            Thread.currentThread().join();
        } catch (IOException e) {
            System.err.println("Failed to start server: " + e.getMessage());
            e.printStackTrace();
        } catch (InterruptedException e) {
            System.out.println("Server interrupted");
        }
    }
}
