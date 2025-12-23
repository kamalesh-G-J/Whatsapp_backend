package DAY6;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.*;

/**
 * WebSocket Server for Real-time Chat Communication
 * Implements RFC 6455 WebSocket Protocol
 */
public class WebSocketServer {
    private final int port;
    private ServerSocket serverSocket;
    private final Map<String, ClientHandler> connectedClients = new ConcurrentHashMap<>();
    private final Map<String, Set<String>> userSessions = new ConcurrentHashMap<>(); // phone -> sessionIds
    private ExecutorService executor;
    private volatile boolean running = true;
    
    public WebSocketServer() {
        this.port = resolvePort();
    }
    
    public void start() throws IOException {
        serverSocket = new ServerSocket(port);
        executor = Executors.newCachedThreadPool();
        
        System.out.println("╔════════════════════════════════════════════╗");
        System.out.println("║    WebSocket Server Started on Port " + port + "    ║");
        System.out.println("╠════════════════════════════════════════════╣");
        System.out.println("║  Features:                                 ║");
        System.out.println("║    • Instant message delivery              ║");
        System.out.println("║    • Typing indicators                     ║");
        System.out.println("║    • Online/Offline status                 ║");
        System.out.println("║    • Read receipts                         ║");
        System.out.println("╚════════════════════════════════════════════╝");
        
        while (running) {
            try {
                Socket clientSocket = serverSocket.accept();
                ClientHandler handler = new ClientHandler(clientSocket, this);
                executor.submit(handler);
            } catch (IOException e) {
                if (running) {
                    System.err.println("Error accepting connection: " + e.getMessage());
                }
            }
        }
    }
    
    public void stop() {
        running = false;
        try {
            if (serverSocket != null) serverSocket.close();
            if (executor != null) executor.shutdown();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
    
    // Register a client with their phone number
    public void registerClient(String sessionId, String userPhone, ClientHandler handler) {
        connectedClients.put(sessionId, handler);
        userSessions.computeIfAbsent(userPhone, k -> ConcurrentHashMap.newKeySet()).add(sessionId);
        
        // Broadcast online status
        broadcastUserStatus(userPhone, true);
        System.out.println("User connected: " + userPhone + " (Session: " + sessionId.substring(0, 8) + "...)");
    }
    
    // Remove a client
    public void removeClient(String sessionId, String userPhone) {
        connectedClients.remove(sessionId);
        if (userPhone != null) {
            Set<String> sessions = userSessions.get(userPhone);
            if (sessions != null) {
                sessions.remove(sessionId);
                if (sessions.isEmpty()) {
                    userSessions.remove(userPhone);
                    broadcastUserStatus(userPhone, false);
                }
            }
        }
        System.out.println("User disconnected: " + userPhone);
    }
    
    // Send message to specific user (all their sessions)
    public void sendToUser(String userPhone, String message) {
        Set<String> sessions = userSessions.get(userPhone);
        if (sessions != null) {
            for (String sessionId : sessions) {
                ClientHandler handler = connectedClients.get(sessionId);
                if (handler != null) {
                    handler.sendMessage(message);
                }
            }
        }
    }
    
    // Broadcast to all connected clients
    public void broadcast(String message) {
        for (ClientHandler handler : connectedClients.values()) {
            handler.sendMessage(message);
        }
    }
    
    // Broadcast user online/offline status
    public void broadcastUserStatus(String userPhone, boolean online) {
        String statusMessage = String.format(
            "{\"type\":\"status\",\"userPhone\":\"%s\",\"online\":%b,\"timestamp\":\"%s\"}",
            userPhone, online, java.time.Instant.now().toString()
        );
        broadcast(statusMessage);
    }
    
    // Get online users
    public Set<String> getOnlineUsers() {
        return new HashSet<>(userSessions.keySet());
    }
    
    public static void main(String[] args) {
        try {
            new WebSocketServer().start();
        } catch (IOException e) {
            System.err.println("Failed to start WebSocket server: " + e.getMessage());
        }
    }

    private int resolvePort() {
        String envPort = System.getenv("WS_PORT");
        if (envPort == null || envPort.isBlank()) {
            envPort = System.getenv("PORT");
        }
        try {
            return envPort != null ? Integer.parseInt(envPort) : 8081;
        } catch (NumberFormatException ex) {
            return 8081;
        }
    }
}

/**
 * Handles individual WebSocket client connections
 */
class ClientHandler implements Runnable {
    private final Socket socket;
    private final WebSocketServer server;
    private InputStream inputStream;
    private OutputStream outputStream;
    private String sessionId;
    private String userPhone;
    private volatile boolean connected = true;
    
    public ClientHandler(Socket socket, WebSocketServer server) {
        this.socket = socket;
        this.server = server;
        this.sessionId = UUID.randomUUID().toString();
    }
    
    @Override
    public void run() {
        try {
            inputStream = socket.getInputStream();
            outputStream = socket.getOutputStream();
            
            // Perform WebSocket handshake
            if (!performHandshake()) {
                socket.close();
                return;
            }
            
            // Read messages
            while (connected && !socket.isClosed()) {
                String message = readWebSocketFrame();
                if (message != null) {
                    handleMessage(message);
                }
            }
        } catch (IOException e) {
            // Connection closed
        } finally {
            server.removeClient(sessionId, userPhone);
            try {
                socket.close();
            } catch (IOException e) {
                // Ignore
            }
        }
    }
    
    private boolean performHandshake() throws IOException {
        BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream));
        String line;
        Map<String, String> headers = new HashMap<>();
        
        // Read HTTP request
        String requestLine = reader.readLine();
        if (requestLine == null || !requestLine.contains("HTTP")) {
            return false;
        }
        
        // Read headers
        while ((line = reader.readLine()) != null && !line.isEmpty()) {
            int colonIndex = line.indexOf(':');
            if (colonIndex > 0) {
                String key = line.substring(0, colonIndex).trim();
                String value = line.substring(colonIndex + 1).trim();
                headers.put(key, value);
            }
        }
        
        // Verify WebSocket upgrade request
        String upgrade = headers.get("Upgrade");
        String connection = headers.get("Connection");
        String wsKey = headers.get("Sec-WebSocket-Key");
        
        if (!"websocket".equalsIgnoreCase(upgrade) || wsKey == null) {
            return false;
        }
        
        // Generate accept key
        String acceptKey = generateAcceptKey(wsKey);
        
        // Send handshake response
        String response = "HTTP/1.1 101 Switching Protocols\r\n" +
                         "Upgrade: websocket\r\n" +
                         "Connection: Upgrade\r\n" +
                         "Sec-WebSocket-Accept: " + acceptKey + "\r\n" +
                         "\r\n";
        outputStream.write(response.getBytes(StandardCharsets.UTF_8));
        outputStream.flush();
        
        return true;
    }
    
    private String generateAcceptKey(String wsKey) {
        try {
            String magic = "258EAFA5-E914-47DA-95CA-C5AB0DC85B11";
            MessageDigest md = MessageDigest.getInstance("SHA-1");
            byte[] hash = md.digest((wsKey + magic).getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hash);
        } catch (Exception e) {
            return "";
        }
    }
    
    private String readWebSocketFrame() throws IOException {
        int firstByte = inputStream.read();
        if (firstByte == -1) {
            connected = false;
            return null;
        }
        
        boolean fin = (firstByte & 0x80) != 0;
        int opcode = firstByte & 0x0F;
        
        // Handle close frame
        if (opcode == 8) {
            connected = false;
            return null;
        }
        
        // Handle ping frame
        if (opcode == 9) {
            // Send pong
            return null;
        }
        
        int secondByte = inputStream.read();
        boolean masked = (secondByte & 0x80) != 0;
        int length = secondByte & 0x7F;
        
        // Extended payload length
        if (length == 126) {
            length = (inputStream.read() << 8) | inputStream.read();
        } else if (length == 127) {
            // 64-bit length (simplified - only reading 4 bytes)
            inputStream.skip(4);
            length = (inputStream.read() << 24) | (inputStream.read() << 16) |
                    (inputStream.read() << 8) | inputStream.read();
        }
        
        // Read mask
        byte[] mask = new byte[4];
        if (masked) {
            inputStream.read(mask);
        }
        
        // Read payload
        byte[] payload = new byte[length];
        int bytesRead = 0;
        while (bytesRead < length) {
            int read = inputStream.read(payload, bytesRead, length - bytesRead);
            if (read == -1) break;
            bytesRead += read;
        }
        
        // Unmask payload
        if (masked) {
            for (int i = 0; i < payload.length; i++) {
                payload[i] ^= mask[i % 4];
            }
        }
        
        return new String(payload, StandardCharsets.UTF_8);
    }
    
    public void sendMessage(String message) {
        try {
            byte[] payload = message.getBytes(StandardCharsets.UTF_8);
            
            // Build frame
            ByteArrayOutputStream frame = new ByteArrayOutputStream();
            frame.write(0x81); // FIN + Text opcode
            
            if (payload.length < 126) {
                frame.write(payload.length);
            } else if (payload.length < 65536) {
                frame.write(126);
                frame.write((payload.length >> 8) & 0xFF);
                frame.write(payload.length & 0xFF);
            } else {
                frame.write(127);
                for (int i = 7; i >= 0; i--) {
                    frame.write((payload.length >> (8 * i)) & 0xFF);
                }
            }
            
            frame.write(payload);
            
            synchronized (outputStream) {
                outputStream.write(frame.toByteArray());
                outputStream.flush();
            }
        } catch (IOException e) {
            connected = false;
        }
    }
    
    private void handleMessage(String message) {
        try {
            // Parse JSON message manually (simple parsing)
            String type = extractJsonValue(message, "type");
            
            switch (type) {
                case "register":
                    userPhone = extractJsonValue(message, "userPhone");
                    server.registerClient(sessionId, userPhone, this);
                    
                    // Send online users list
                    StringBuilder onlineList = new StringBuilder("{\"type\":\"onlineUsers\",\"users\":[");
                    boolean first = true;
                    for (String phone : server.getOnlineUsers()) {
                        if (!first) onlineList.append(",");
                        onlineList.append("\"").append(phone).append("\"");
                        first = false;
                    }
                    onlineList.append("]}");
                    sendMessage(onlineList.toString());
                    break;
                    
                case "message":
                    String recipientPhone = extractJsonValue(message, "recipientPhone");
                    String senderName = extractJsonValue(message, "senderName");
                    String content = extractJsonValue(message, "content");
                    String chatId = extractJsonValue(message, "chatId");
                    
                    // Format time as HH:mm
                    java.time.LocalDateTime now = java.time.LocalDateTime.now();
                    String timeStr = String.format("%02d:%02d", now.getHour(), now.getMinute());
                    
                    // Create message for recipient
                    String msgToSend = String.format(
                        "{\"type\":\"message\",\"chatId\":\"%s\",\"senderPhone\":\"%s\",\"senderName\":\"%s\",\"content\":\"%s\",\"timestamp\":\"%s\"}",
                        chatId, userPhone, senderName, escapeJson(content), timeStr
                    );
                    
                    // Send to recipient
                    server.sendToUser(recipientPhone, msgToSend);
                    
                    // Echo back to sender for confirmation
                    sendMessage(msgToSend);
                    
                    System.out.println("Message: " + senderName + " -> " + recipientPhone + ": " + content);
                    break;
                    
                case "typing":
                    String typingTo = extractJsonValue(message, "recipientPhone");
                    boolean isTyping = "true".equals(extractJsonValue(message, "isTyping"));
                    
                    String typingMsg = String.format(
                        "{\"type\":\"typing\",\"userPhone\":\"%s\",\"isTyping\":%b}",
                        userPhone, isTyping
                    );
                    server.sendToUser(typingTo, typingMsg);
                    break;
                    
                case "read":
                    String readChatId = extractJsonValue(message, "chatId");
                    String readBy = extractJsonValue(message, "readBy");
                    
                    // Broadcast read receipt
                    String readMsg = String.format(
                        "{\"type\":\"read\",\"chatId\":\"%s\",\"readBy\":\"%s\",\"timestamp\":\"%s\"}",
                        readChatId, readBy, java.time.Instant.now().toString()
                    );
                    server.broadcast(readMsg);
                    break;
                    
                default:
                    System.out.println("Unknown message type: " + type);
            }
        } catch (Exception e) {
            System.err.println("Error handling message: " + e.getMessage());
        }
    }
    
    private String extractJsonValue(String json, String key) {
        String searchKey = "\"" + key + "\":";
        int keyIndex = json.indexOf(searchKey);
        if (keyIndex == -1) return "";
        
        int valueStart = keyIndex + searchKey.length();
        while (valueStart < json.length() && Character.isWhitespace(json.charAt(valueStart))) {
            valueStart++;
        }
        
        if (valueStart >= json.length()) return "";
        
        char firstChar = json.charAt(valueStart);
        if (firstChar == '"') {
            // String value
            int valueEnd = json.indexOf('"', valueStart + 1);
            if (valueEnd == -1) return "";
            return json.substring(valueStart + 1, valueEnd);
        } else if (firstChar == 't' || firstChar == 'f') {
            // Boolean
            if (json.substring(valueStart).startsWith("true")) return "true";
            if (json.substring(valueStart).startsWith("false")) return "false";
        } else if (Character.isDigit(firstChar) || firstChar == '-') {
            // Number
            int valueEnd = valueStart;
            while (valueEnd < json.length() && (Character.isDigit(json.charAt(valueEnd)) || json.charAt(valueEnd) == '.' || json.charAt(valueEnd) == '-')) {
                valueEnd++;
            }
            return json.substring(valueStart, valueEnd);
        }
        
        return "";
    }
    
    private String escapeJson(String text) {
        return text.replace("\\", "\\\\")
                   .replace("\"", "\\\"")
                   .replace("\n", "\\n")
                   .replace("\r", "\\r")
                   .replace("\t", "\\t");
    }
}
