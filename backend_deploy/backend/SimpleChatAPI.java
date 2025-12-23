package DAY6;

import com.sun.net.httpserver.*;
import java.io.*;
import java.net.InetSocketAddress;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Simple REST API Handler using built-in Java JSON-like formatting
 */
public class SimpleChatAPI {
    private InMemoryChatStorage storage;
    
    public SimpleChatAPI() {
        this.storage = InMemoryChatStorage.getInstance();
    }
    
    public HttpHandler createMessageHandler() {
        return exchange -> {
            addCorsHeaders(exchange);
            
            if ("OPTIONS".equals(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(200, -1);
                return;
            }
            
            try {
                if ("POST".equals(exchange.getRequestMethod())) {
                    handlePostMessage(exchange);
                } else if ("GET".equals(exchange.getRequestMethod())) {
                    handleGetMessages(exchange);
                } else {
                    sendResponse(exchange, 405, "{\"error\": \"Method Not Allowed\"}");
                }
            } catch (Exception e) {
                sendResponse(exchange, 500, "{\"error\": \"" + e.getMessage() + "\"}");
            }
        };
    }
    
    public HttpHandler createChatHandler() {
        return exchange -> {
            addCorsHeaders(exchange);
            
            if ("OPTIONS".equals(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(200, -1);
                return;
            }
            
            try {
                if ("POST".equals(exchange.getRequestMethod())) {
                    handleCreateChat(exchange);
                } else if ("GET".equals(exchange.getRequestMethod())) {
                    handleGetChats(exchange);
                } else {
                    sendResponse(exchange, 405, "{\"error\": \"Method Not Allowed\"}");
                }
            } catch (Exception e) {
                sendResponse(exchange, 500, "{\"error\": \"" + e.getMessage() + "\"}");
            }
        };
    }
    
    public HttpHandler createUsersHandler() {
        return exchange -> {
            addCorsHeaders(exchange);
            
            if ("OPTIONS".equals(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(200, -1);
                return;
            }
            
            try {
                if ("GET".equals(exchange.getRequestMethod())) {
                    handleGetUsers(exchange);
                } else {
                    sendResponse(exchange, 405, "{\"error\": \"Method Not Allowed\"}");
                }
            } catch (Exception e) {
                sendResponse(exchange, 500, "{\"error\": \"" + e.getMessage() + "\"}");
            }
        };
    }
    
    private void handlePostMessage(HttpExchange exchange) throws IOException {
        String body = readRequestBody(exchange);
        Map<String, String> params = parseJsonSimple(body);
        
        String chatId = params.get("chatId");
        String senderName = params.get("senderName");
        String senderPhone = params.get("senderPhone");
        String content = params.get("content");
        String messageType = params.getOrDefault("messageType", "TEXT");
        
        if (chatId == null || content == null || senderName == null) {
            sendResponse(exchange, 400, "{\"error\": \"Missing required fields\"}");
            return;
        }
        
        String messageId = "MSG_" + System.currentTimeMillis();
        ChatMessage message = new ChatMessage(
                messageId, chatId, senderName, senderPhone,
                content, messageType, LocalDateTime.now(), null
        );
        
        storage.saveMessage(message);
        
        String response = String.format(
            "{\"success\": true, \"messageId\": \"%s\", \"timestamp\": \"%s\"}",
            messageId, LocalDateTime.now().toString()
        );
        sendResponse(exchange, 200, response);
    }
    
    private void handleGetMessages(HttpExchange exchange) throws IOException {
        String query = exchange.getRequestURI().getQuery();
        String chatId = extractParam(query, "chatId");
        
        if (chatId == null || chatId.isEmpty()) {
            sendResponse(exchange, 400, "{\"error\": \"chatId is required\"}");
            return;
        }
        
        List<ChatMessage> messages = storage.getRecentMessages(chatId, 50);
        
        StringBuilder jsonArray = new StringBuilder("[");
        for (int i = 0; i < messages.size(); i++) {
            ChatMessage msg = messages.get(i);
            if (i > 0) jsonArray.append(",");
            jsonArray.append(String.format(
                "{\"messageId\":\"%s\",\"chatId\":\"%s\",\"senderName\":\"%s\",\"senderPhone\":\"%s\",\"content\":\"%s\",\"messageType\":\"%s\",\"timestamp\":\"%s\",\"isRead\":%s}",
                msg.getMessageId(),
                msg.getChatId(),
                escapeJson(msg.getSenderName()),
                msg.getSenderPhone(),
                escapeJson(msg.getContent()),
                msg.getMessageType(),
                msg.getTimestamp().toString(),
                msg.isRead()
            ));
        }
        jsonArray.append("]");
        
        String response = String.format(
            "{\"chatId\":\"%s\",\"messages\":%s,\"count\":%d}",
            chatId, jsonArray.toString(), messages.size()
        );
        sendResponse(exchange, 200, response);
    }
    
    private void handleCreateChat(HttpExchange exchange) throws IOException {
        String body = readRequestBody(exchange);
        Map<String, String> params = parseJsonSimple(body);
        
        String user1Phone = params.get("user1Phone");
        String user2Phone = params.get("user2Phone");
        String user1Name = params.get("user1Name");
        String user2Name = params.get("user2Name");
        
        if (user1Phone == null || user2Phone == null) {
            sendResponse(exchange, 400, "{\"error\": \"Missing user information\"}");
            return;
        }
        
        String chatId = "CHAT_" + System.currentTimeMillis();
        String chatName = (user1Name != null ? user1Name : "User1") + " & " + (user2Name != null ? user2Name : "User2");
        
        storage.createChat(chatId, chatName, Arrays.asList(user1Phone, user2Phone), "INDIVIDUAL");
        
        String response = String.format(
            "{\"success\":true,\"chatId\":\"%s\",\"chatName\":\"%s\"}",
            chatId, chatName
        );
        sendResponse(exchange, 201, response);
    }
    
    private void handleGetChats(HttpExchange exchange) throws IOException {
        String query = exchange.getRequestURI().getQuery();
        String userPhone = extractParam(query, "userPhone");
        
        if (userPhone == null || userPhone.isEmpty()) {
            sendResponse(exchange, 400, "{\"error\": \"userPhone is required\"}");
            return;
        }
        
        List<Map<String, Object>> chats = storage.getChatsByParticipant(userPhone);
        
        StringBuilder jsonArray = new StringBuilder("[");
        for (int i = 0; i < chats.size(); i++) {
            Map<String, Object> chat = chats.get(i);
            if (i > 0) jsonArray.append(",");
            jsonArray.append(String.format(
                "{\"chatId\":\"%s\",\"chatName\":\"%s\",\"chatType\":\"%s\",\"isArchived\":%s,\"isMuted\":%s}",
                chat.get("chatId"),
                escapeJson((String)chat.get("chatName")),
                chat.get("chatType"),
                chat.get("isArchived"),
                chat.get("isMuted")
            ));
        }
        jsonArray.append("]");
        
        String response = String.format(
            "{\"userPhone\":\"%s\",\"chats\":%s,\"count\":%d}",
            userPhone, jsonArray.toString(), chats.size()
        );
        sendResponse(exchange, 200, response);
    }
    
    private void handleGetUsers(HttpExchange exchange) throws IOException {
        List<Map<String, Object>> users = storage.getAllUsers();
        
        StringBuilder jsonArray = new StringBuilder("[");
        for (int i = 0; i < users.size(); i++) {
            Map<String, Object> user = users.get(i);
            if (i > 0) jsonArray.append(",");
            jsonArray.append(String.format(
                "{\"phone\":\"%s\",\"name\":\"%s\",\"bio\":\"%s\"}",
                user.get("phone"),
                escapeJson((String)user.get("name")),
                escapeJson((String)user.get("bio"))
            ));
        }
        jsonArray.append("]");
        
        String response = String.format("{\"users\":%s,\"count\":%d}", jsonArray.toString(), users.size());
        sendResponse(exchange, 200, response);
    }
    
    private String readRequestBody(HttpExchange exchange) throws IOException {
        InputStream is = exchange.getRequestBody();
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        byte[] data = new byte[1024];
        int len;
        while ((len = is.read(data)) != -1) {
            buffer.write(data, 0, len);
        }
        return buffer.toString("UTF-8");
    }
    
    private void addCorsHeaders(HttpExchange exchange) {
        exchange.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().add("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
        exchange.getResponseHeaders().add("Access-Control-Allow-Headers", "Content-Type, Authorization");
    }
    
    private void sendResponse(HttpExchange exchange, int statusCode, String response) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        byte[] responseBytes = response.getBytes("UTF-8");
        exchange.sendResponseHeaders(statusCode, responseBytes.length);
        OutputStream os = exchange.getResponseBody();
        os.write(responseBytes);
        os.close();
    }
    
    private String extractParam(String query, String paramName) {
        if (query == null) return null;
        String[] params = query.split("&");
        for (String param : params) {
            String[] pair = param.split("=");
            if (pair.length == 2 && pair[0].equals(paramName)) {
                try {
                    return java.net.URLDecoder.decode(pair[1], "UTF-8");
                } catch (Exception e) {
                    return pair[1];
                }
            }
        }
        return null;
    }
    
    // Simple JSON parser for flat objects
    private Map<String, String> parseJsonSimple(String json) {
        Map<String, String> result = new HashMap<>();
        if (json == null || json.isEmpty()) return result;
        
        json = json.trim();
        if (json.startsWith("{")) json = json.substring(1);
        if (json.endsWith("}")) json = json.substring(0, json.length() - 1);
        
        // Simple parser for key-value pairs
        StringBuilder key = new StringBuilder();
        StringBuilder value = new StringBuilder();
        boolean inKey = true;
        boolean inQuotes = false;
        boolean inValue = false;
        
        for (int i = 0; i < json.length(); i++) {
            char c = json.charAt(i);
            
            if (c == '"') {
                inQuotes = !inQuotes;
                continue;
            }
            
            if (!inQuotes) {
                if (c == ':') {
                    inKey = false;
                    inValue = true;
                    continue;
                }
                if (c == ',' || i == json.length() - 1) {
                    if (i == json.length() - 1 && c != ',') {
                        value.append(c);
                    }
                    String k = key.toString().trim();
                    String v = value.toString().trim();
                    if (!k.isEmpty()) {
                        result.put(k, v);
                    }
                    key = new StringBuilder();
                    value = new StringBuilder();
                    inKey = true;
                    inValue = false;
                    continue;
                }
            }
            
            if (inKey) {
                key.append(c);
            } else if (inValue) {
                value.append(c);
            }
        }
        
        return result;
    }
    
    private String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}
