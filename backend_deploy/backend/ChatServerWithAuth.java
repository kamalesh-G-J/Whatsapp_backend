package DAY6;

import com.sun.net.httpserver.*;
import java.io.*;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * WhatsApp Chat Server with Login/Logout and Persistent Database
 */
public class ChatServerWithAuth {
    private static final int PORT = 8080;
    private HttpServer httpServer;
    private FileBasedDB db;
    
    public ChatServerWithAuth() {
        this.db = FileBasedDB.getInstance();
    }
    
    public void start() throws IOException {
        httpServer = HttpServer.create(new InetSocketAddress(PORT), 0);
        
        // Auth endpoints
        httpServer.createContext("/api/login", this::handleLogin);
        httpServer.createContext("/api/logout", this::handleLogout);
        httpServer.createContext("/api/register", this::handleRegister);
        httpServer.createContext("/api/check-session", this::handleCheckSession);
        
        // Chat endpoints
        httpServer.createContext("/api/messages", this::handleMessages);
        httpServer.createContext("/api/chats", this::handleChats);
        httpServer.createContext("/api/users", this::handleUsers);
        httpServer.createContext("/api/health", this::handleHealth);
        
        httpServer.setExecutor(null);
        httpServer.start();
        
        printStartupBanner();
    }
    
    private void printStartupBanner() {
        System.out.println("\n╔═══════════════════════════════════════════════════════════╗");
        System.out.println("║     WhatsApp Chat Server with Authentication Started!     ║");
        System.out.println("╠═══════════════════════════════════════════════════════════╣");
        System.out.println("║  Server running on: http://localhost:" + PORT + "                 ║");
        System.out.println("╠═══════════════════════════════════════════════════════════╣");
        System.out.println("║  Auth Endpoints:                                          ║");
        System.out.println("║    POST /api/login         - Login with credentials       ║");
        System.out.println("║    POST /api/logout        - Logout and end session       ║");
        System.out.println("║    POST /api/register      - Register new user            ║");
        System.out.println("║    GET  /api/check-session - Verify session               ║");
        System.out.println("╠═══════════════════════════════════════════════════════════╣");
        System.out.println("║  Chat Endpoints:                                          ║");
        System.out.println("║    POST /api/messages      - Send a message               ║");
        System.out.println("║    GET  /api/messages      - Get chat messages            ║");
        System.out.println("║    GET  /api/chats         - Get user chats               ║");
        System.out.println("║    GET  /api/users         - Get all users                ║");
        System.out.println("╠═══════════════════════════════════════════════════════════╣");
        System.out.println("║  Default Login Credentials:                               ║");
        System.out.println("║    Chandramuhilan / chandra123                            ║");
        System.out.println("║    Anbu / anbu123                                         ║");
        System.out.println("║    Charlie / charlie123                                   ║");
        System.out.println("╠═══════════════════════════════════════════════════════════╣");
        System.out.println("║  Data persisted to: ./whatsapp_db/                        ║");
        System.out.println("║  Press Ctrl+C to stop the server                          ║");
        System.out.println("╚═══════════════════════════════════════════════════════════╝\n");
    }
    
    // ==================== AUTH HANDLERS ====================
    
    private void handleLogin(HttpExchange exchange) throws IOException {
        addCorsHeaders(exchange);
        
        if ("OPTIONS".equals(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(200, -1);
            return;
        }
        
        if ("POST".equals(exchange.getRequestMethod())) {
            String body = readRequestBody(exchange);
            Map<String, String> params = parseJsonBody(body);
            
            String username = params.get("username");
            String password = params.get("password");
            
            System.out.println("Login attempt: " + username);
            
            if (db.authenticateUser(username, password)) {
                Map<String, String> user = db.getUserByName(username);
                if (user == null) user = db.getUser(username);
                
                String sessionId = db.createSession(user.get("phone"));
                
                String response = String.format(
                    "{\"success\":true,\"sessionId\":\"%s\",\"user\":{\"userName\":\"%s\",\"userPhone\":\"%s\",\"status\":\"%s\"}}",
                    sessionId,
                    user.get("name"),
                    user.get("phone"),
                    user.get("status")
                );
                
                System.out.println("Login successful: " + user.get("name"));
                sendResponse(exchange, 200, response);
            } else {
                System.out.println("Login failed: Invalid credentials");
                sendResponse(exchange, 401, "{\"success\":false,\"error\":\"Invalid username or password\"}");
            }
        } else {
            sendResponse(exchange, 405, "{\"error\":\"Method not allowed\"}");
        }
    }
    
    private void handleLogout(HttpExchange exchange) throws IOException {
        addCorsHeaders(exchange);
        
        if ("OPTIONS".equals(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(200, -1);
            return;
        }
        
        if ("POST".equals(exchange.getRequestMethod())) {
            String body = readRequestBody(exchange);
            Map<String, String> params = parseJsonBody(body);
            String sessionId = params.get("sessionId");
            
            if (sessionId != null) {
                db.invalidateSession(sessionId);
                System.out.println("Session invalidated: " + sessionId);
            }
            
            sendResponse(exchange, 200, "{\"success\":true,\"message\":\"Logged out successfully\"}");
        } else {
            sendResponse(exchange, 405, "{\"error\":\"Method not allowed\"}");
        }
    }
    
    private void handleRegister(HttpExchange exchange) throws IOException {
        addCorsHeaders(exchange);
        
        if ("OPTIONS".equals(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(200, -1);
            return;
        }
        
        if ("POST".equals(exchange.getRequestMethod())) {
            String body = readRequestBody(exchange);
            Map<String, String> params = parseJsonBody(body);
            
            String username = params.get("username");
            String password = params.get("password");
            String phone = params.get("phone");
            
            if (username == null || password == null || phone == null) {
                sendResponse(exchange, 400, "{\"success\":false,\"error\":\"Missing required fields\"}");
                return;
            }
            
            // Check if user already exists
            if (db.getUserByName(username) != null || db.getUser(phone) != null) {
                sendResponse(exchange, 400, "{\"success\":false,\"error\":\"User already exists\"}");
                return;
            }
            
            db.addUser(phone, username, password);
            
            // Create chats with existing users
            for (Map<String, String> existingUser : db.getAllUsers()) {
                if (!existingUser.get("phone").equals(phone)) {
                    db.createChat(phone, existingUser.get("phone"));
                }
            }
            
            sendResponse(exchange, 200, "{\"success\":true,\"message\":\"Registration successful\"}");
        } else {
            sendResponse(exchange, 405, "{\"error\":\"Method not allowed\"}");
        }
    }
    
    private void handleCheckSession(HttpExchange exchange) throws IOException {
        addCorsHeaders(exchange);
        
        if ("OPTIONS".equals(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(200, -1);
            return;
        }
        
        if ("GET".equals(exchange.getRequestMethod())) {
            String query = exchange.getRequestURI().getQuery();
            String sessionId = getQueryParam(query, "sessionId");
            
            if (sessionId != null) {
                String userPhone = db.getSessionUser(sessionId);
                if (userPhone != null) {
                    Map<String, String> user = db.getUser(userPhone);
                    if (user != null) {
                        String response = String.format(
                            "{\"valid\":true,\"user\":{\"userName\":\"%s\",\"userPhone\":\"%s\",\"status\":\"%s\"}}",
                            user.get("name"),
                            user.get("phone"),
                            user.get("status")
                        );
                        sendResponse(exchange, 200, response);
                        return;
                    }
                }
            }
            sendResponse(exchange, 200, "{\"valid\":false}");
        } else {
            sendResponse(exchange, 405, "{\"error\":\"Method not allowed\"}");
        }
    }
    
    // ==================== CHAT HANDLERS ====================
    
    private void handleMessages(HttpExchange exchange) throws IOException {
        addCorsHeaders(exchange);
        
        if ("OPTIONS".equals(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(200, -1);
            return;
        }
        
        if ("GET".equals(exchange.getRequestMethod())) {
            String query = exchange.getRequestURI().getQuery();
            String chatId = getQueryParam(query, "chatId");
            
            if (chatId == null) {
                sendResponse(exchange, 400, "{\"error\":\"chatId required\"}");
                return;
            }
            
            List<Map<String, String>> messages = db.getRecentMessages(chatId, 100);
            StringBuilder json = new StringBuilder("[");
            for (int i = 0; i < messages.size(); i++) {
                if (i > 0) json.append(",");
                Map<String, String> msg = messages.get(i);
                json.append(String.format(
                    "{\"messageId\":\"%s\",\"chatId\":\"%s\",\"senderName\":\"%s\",\"senderPhone\":\"%s\",\"content\":\"%s\",\"messageType\":\"%s\",\"timestamp\":\"%s\"}",
                    msg.get("messageId"),
                    msg.get("chatId"),
                    msg.get("senderName"),
                    msg.get("senderPhone"),
                    escapeJson(msg.get("content")),
                    msg.get("messageType"),
                    msg.get("timestamp")
                ));
            }
            json.append("]");
            sendResponse(exchange, 200, json.toString());
            
        } else if ("POST".equals(exchange.getRequestMethod())) {
            String body = readRequestBody(exchange);
            Map<String, String> params = parseJsonBody(body);
            
            String chatId = params.get("chatId");
            String senderPhone = params.get("senderPhone");
            String senderName = params.get("senderName");
            String content = params.get("content");
            String messageType = params.getOrDefault("messageType", "TEXT");
            
            // If chatId not provided, try to find or create chat
            if (chatId == null && params.containsKey("recipientPhone")) {
                String recipientPhone = params.get("recipientPhone");
                chatId = db.findChatBetweenUsers(senderPhone, recipientPhone);
                if (chatId == null) {
                    chatId = db.createChat(senderPhone, recipientPhone);
                }
            }
            
            if (chatId == null || senderPhone == null || content == null) {
                sendResponse(exchange, 400, "{\"error\":\"Missing required fields\"}");
                return;
            }
            
            String messageId = db.saveMessage(chatId, senderPhone, senderName, content, messageType);
            sendResponse(exchange, 200, String.format("{\"success\":true,\"messageId\":\"%s\"}", messageId));
        } else {
            sendResponse(exchange, 405, "{\"error\":\"Method not allowed\"}");
        }
    }
    
    private void handleChats(HttpExchange exchange) throws IOException {
        addCorsHeaders(exchange);
        
        if ("OPTIONS".equals(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(200, -1);
            return;
        }
        
        if ("GET".equals(exchange.getRequestMethod())) {
            String query = exchange.getRequestURI().getQuery();
            String userPhone = getQueryParam(query, "userPhone");
            
            if (userPhone == null) {
                sendResponse(exchange, 400, "{\"error\":\"userPhone required\"}");
                return;
            }
            
            List<Map<String, Object>> chats = db.getChatsByUser(userPhone);
            StringBuilder json = new StringBuilder("[");
            for (int i = 0; i < chats.size(); i++) {
                if (i > 0) json.append(",");
                Map<String, Object> chat = chats.get(i);
                
                // Get messages for this chat
                String chatId = (String) chat.get("chatId");
                List<Map<String, String>> messages = db.getRecentMessages(chatId, 50);
                
                json.append("{");
                json.append(String.format("\"ChatId\":\"%s\",", chatId));
                json.append(String.format("\"ChatName\":\"%s\",", chat.get("displayName")));
                json.append(String.format("\"lastMessage\":\"%s\",", 
                    escapeJson((String) chat.getOrDefault("lastMessage", ""))));
                json.append(String.format("\"lastMessageTime\":\"%s\",",
                    chat.getOrDefault("lastMessageTime", "")));
                
                // Add messages array
                json.append("\"ChatMessages\":[");
                for (int j = 0; j < messages.size(); j++) {
                    if (j > 0) json.append(",");
                    Map<String, String> msg = messages.get(j);
                    json.append(String.format(
                        "{\"messageId\":\"%s\",\"senderName\":\"%s\",\"senderPhone\":\"%s\",\"content\":\"%s\",\"messageType\":\"%s\",\"timestamp\":\"%s\"}",
                        msg.get("messageId"),
                        msg.get("senderName"),
                        msg.get("senderPhone"),
                        escapeJson(msg.get("content")),
                        msg.get("messageType"),
                        msg.get("timestamp")
                    ));
                }
                json.append("]");
                json.append("}");
            }
            json.append("]");
            sendResponse(exchange, 200, json.toString());
            
        } else if ("POST".equals(exchange.getRequestMethod())) {
            String body = readRequestBody(exchange);
            Map<String, String> params = parseJsonBody(body);
            
            String phone1 = params.get("phone1");
            String phone2 = params.get("phone2");
            
            if (phone1 == null || phone2 == null) {
                sendResponse(exchange, 400, "{\"error\":\"Both phone numbers required\"}");
                return;
            }
            
            String chatId = db.createChat(phone1, phone2);
            sendResponse(exchange, 200, String.format("{\"success\":true,\"chatId\":\"%s\"}", chatId));
        } else {
            sendResponse(exchange, 405, "{\"error\":\"Method not allowed\"}");
        }
    }
    
    private void handleUsers(HttpExchange exchange) throws IOException {
        addCorsHeaders(exchange);
        
        if ("OPTIONS".equals(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(200, -1);
            return;
        }
        
        if ("GET".equals(exchange.getRequestMethod())) {
            List<Map<String, String>> users = db.getAllUsers();
            StringBuilder json = new StringBuilder("[");
            for (int i = 0; i < users.size(); i++) {
                if (i > 0) json.append(",");
                Map<String, String> user = users.get(i);
                json.append(String.format(
                    "{\"userName\":\"%s\",\"userPhone\":\"%s\",\"status\":\"%s\"}",
                    user.get("name"),
                    user.get("phone"),
                    user.get("status")
                ));
            }
            json.append("]");
            sendResponse(exchange, 200, json.toString());
        } else {
            sendResponse(exchange, 405, "{\"error\":\"Method not allowed\"}");
        }
    }
    
    private void handleHealth(HttpExchange exchange) throws IOException {
        addCorsHeaders(exchange);
        sendResponse(exchange, 200, "{\"status\":\"OK\",\"message\":\"Server is running\"}");
    }
    
    // ==================== UTILITY METHODS ====================
    
    private void addCorsHeaders(HttpExchange exchange) {
        exchange.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().add("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
        exchange.getResponseHeaders().add("Access-Control-Allow-Headers", "Content-Type, Authorization");
        exchange.getResponseHeaders().set("Content-Type", "application/json");
    }
    
    private String readRequestBody(HttpExchange exchange) throws IOException {
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(exchange.getRequestBody(), StandardCharsets.UTF_8))) {
            StringBuilder body = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                body.append(line);
            }
            return body.toString();
        }
    }
    
    private Map<String, String> parseJsonBody(String json) {
        Map<String, String> result = new HashMap<>();
        if (json == null || json.isEmpty()) return result;
        
        json = json.trim();
        if (json.startsWith("{")) json = json.substring(1);
        if (json.endsWith("}")) json = json.substring(0, json.length() - 1);
        
        // Handle quoted strings with commas inside
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        List<String> pairs = new ArrayList<>();
        
        for (int i = 0; i < json.length(); i++) {
            char c = json.charAt(i);
            if (c == '"') {
                inQuotes = !inQuotes;
                current.append(c);
            } else if (c == ',' && !inQuotes) {
                pairs.add(current.toString().trim());
                current = new StringBuilder();
            } else {
                current.append(c);
            }
        }
        if (current.length() > 0) {
            pairs.add(current.toString().trim());
        }
        
        for (String pair : pairs) {
            int colonPos = pair.indexOf(':');
            if (colonPos > 0) {
                String key = pair.substring(0, colonPos).trim().replace("\"", "");
                String value = pair.substring(colonPos + 1).trim().replace("\"", "");
                result.put(key, value);
            }
        }
        return result;
    }
    
    private String getQueryParam(String query, String param) {
        if (query == null) return null;
        for (String pair : query.split("&")) {
            String[] kv = pair.split("=");
            if (kv.length == 2 && kv[0].equals(param)) {
                return java.net.URLDecoder.decode(kv[1], StandardCharsets.UTF_8);
            }
        }
        return null;
    }
    
    private void sendResponse(HttpExchange exchange, int statusCode, String response) throws IOException {
        byte[] bytes = response.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
    
    private String escapeJson(String value) {
        if (value == null) return "";
        return value.replace("\\", "\\\\")
                   .replace("\"", "\\\"")
                   .replace("\n", "\\n")
                   .replace("\r", "\\r");
    }
    
    public void stop() {
        if (httpServer != null) {
            httpServer.stop(0);
            System.out.println("Server stopped.");
        }
    }
    
    public static void main(String[] args) {
        try {
            ChatServerWithAuth server = new ChatServerWithAuth();
            server.start();
            
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                System.out.println("\nShutting down server...");
                server.stop();
            }));
            
            Thread.currentThread().join();
        } catch (IOException e) {
            System.err.println("Failed to start server: " + e.getMessage());
            e.printStackTrace();
        } catch (InterruptedException e) {
            System.out.println("Server interrupted");
        }
    }
}
