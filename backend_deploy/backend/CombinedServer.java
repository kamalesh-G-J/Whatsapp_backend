package DAY6;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Combined Server - Runs both HTTP REST API and WebSocket Server
 * 
 * HTTP Server (Port 8080): REST API for login, chats, messages
 * WebSocket Server (Port 8081): Real-time messaging
 */
public class CombinedServer {
    
    public static void main(String[] args) {
        ExecutorService executor = Executors.newFixedThreadPool(2);
        
        System.out.println("╔══════════════════════════════════════════════════════════════╗");
        System.out.println("║           WhatsApp Clone - Combined Server                   ║");
        System.out.println("╠══════════════════════════════════════════════════════════════╣");
        System.out.println("║  Starting HTTP REST API Server (Port 8080)...                ║");
        System.out.println("║  Starting WebSocket Server (Port 8081)...                    ║");
        System.out.println("╚══════════════════════════════════════════════════════════════╝");
        System.out.println();
        
        // Start HTTP Server
        executor.submit(() -> {
            try {
                WhatsAppHTTPServer httpServer = new WhatsAppHTTPServer();
                httpServer.start();
            } catch (IOException e) {
                System.err.println("Failed to start HTTP server: " + e.getMessage());
            }
        });
        
        // Small delay to let HTTP server start first
        try {
            Thread.sleep(1000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        // Start WebSocket Server
        executor.submit(() -> {
            try {
                new WebSocketServer().start();
            } catch (IOException e) {
                System.err.println("Failed to start WebSocket server: " + e.getMessage());
            }
        });
        
        // Shutdown hook
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("\nShutting down servers...");
            executor.shutdownNow();
        }));
    }
}
