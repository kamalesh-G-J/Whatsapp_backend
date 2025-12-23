package DAY6;

import java.io.*;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * File-based Database - Persists data to JSON files (MongoDB-like storage)
 * Data persists across server restarts
 */
public class FileBasedDB {
    private static FileBasedDB instance;
    private static final String DB_FOLDER = "whatsapp_db";
    private static final String USERS_FILE = "users.json";
    private static final String CHATS_FILE = "chats.json";
    private static final String MESSAGES_FILE = "messages.json";
    private static final String SESSIONS_FILE = "sessions.json";
    
    private Map<String, Map<String, String>> users;           // phone -> user data
    private Map<String, Map<String, Object>> chats;           // chatId -> chat data
    private Map<String, List<Map<String, String>>> messages;  // chatId -> messages
    private Map<String, String> sessions;                     // sessionId -> phone
    
    private FileBasedDB() {
        users = new ConcurrentHashMap<>();
        chats = new ConcurrentHashMap<>();
        messages = new ConcurrentHashMap<>();
        sessions = new ConcurrentHashMap<>();
        
        initializeDatabase();
    }
    
    public static synchronized FileBasedDB getInstance() {
        if (instance == null) {
            instance = new FileBasedDB();
        }
        return instance;
    }
    
    private void initializeDatabase() {
        try {
            // Create DB folder if not exists
            Path dbPath = Paths.get(DB_FOLDER);
            if (!Files.exists(dbPath)) {
                Files.createDirectories(dbPath);
                System.out.println("Created database folder: " + dbPath.toAbsolutePath());
            }
            
            // Load existing data
            loadUsers();
            loadChats();
            loadMessages();
            loadSessions();
            
            // Initialize default users if empty
            if (users.isEmpty()) {
                initializeDefaultData();
            }
            
            System.out.println("Database initialized with " + users.size() + " users, " + 
                             chats.size() + " chats, " + getTotalMessages() + " messages");
            
        } catch (IOException e) {
            System.err.println("Error initializing database: " + e.getMessage());
            initializeDefaultData();
        }
    }
    
    private void initializeDefaultData() {
        System.out.println("Initializing default users...");
        
        // Add default users
        addUser("9845631270", "Chandramuhilan", "chandra123");
        addUser("824785125", "Anbu", "anbu123");
        addUser("9994781357", "Charlie", "charlie123");
        
        // Create default chats
        String chat1 = createChat("9845631270", "824785125");
        String chat2 = createChat("9845631270", "9994781357");
        String chat3 = createChat("824785125", "9994781357");
        
        // Add sample messages
        if (chat1 != null) {
            saveMessage(chat1, "824785125", "Anbu", "Hey Chandra! How are you?", "TEXT");
            saveMessage(chat1, "9845631270", "Chandramuhilan", "I'm doing great! Working on this chat app.", "TEXT");
        }
        if (chat2 != null) {
            saveMessage(chat2, "9994781357", "Charlie", "Hello Chandra!", "TEXT");
        }
        if (chat3 != null) {
            saveMessage(chat3, "824785125", "Anbu", "Hi Charlie! How's it going?", "TEXT");
        }
        
        System.out.println("Default data initialized successfully!");
    }
    
    // ==================== USER OPERATIONS ====================
    
    public void addUser(String phone, String name, String password) {
        Map<String, String> user = new HashMap<>();
        user.put("phone", phone);
        user.put("name", name);
        user.put("password", password);
        user.put("status", "Hey there! I am using WhatsApp");
        user.put("createdAt", LocalDateTime.now().toString());
        users.put(phone, user);
        saveUsers();
        System.out.println("User added: " + name + " (" + phone + ")");
    }
    
    public Map<String, String> getUser(String phone) {
        return users.get(phone);
    }
    
    public Map<String, String> getUserByName(String name) {
        for (Map<String, String> user : users.values()) {
            if (user.get("name").equalsIgnoreCase(name)) {
                return user;
            }
        }
        return null;
    }
    
    public boolean authenticateUser(String username, String password) {
        // Try to find by name first, then by phone
        Map<String, String> user = getUserByName(username);
        if (user == null) {
            user = getUser(username);
        }
        
        if (user != null && user.get("password").equals(password)) {
            return true;
        }
        return false;
    }
    
    public List<Map<String, String>> getAllUsers() {
        return new ArrayList<>(users.values());
    }
    
    // ==================== SESSION OPERATIONS ====================
    
    public String createSession(String phone) {
        String sessionId = UUID.randomUUID().toString();
        sessions.put(sessionId, phone);
        saveSessions();
        return sessionId;
    }
    
    public String getSessionUser(String sessionId) {
        return sessions.get(sessionId);
    }
    
    public void invalidateSession(String sessionId) {
        sessions.remove(sessionId);
        saveSessions();
    }
    
    public void clearAllSessions() {
        sessions.clear();
        saveSessions();
        System.out.println("All sessions cleared");
    }
    
    // ==================== CHAT OPERATIONS ====================
    
    public String createChat(String phone1, String phone2) {
        // Check if chat already exists
        for (Map.Entry<String, Map<String, Object>> entry : chats.entrySet()) {
            @SuppressWarnings("unchecked")
            List<String> participants = (List<String>) entry.getValue().get("participants");
            if (participants.contains(phone1) && participants.contains(phone2)) {
                return entry.getKey();
            }
        }
        
        String chatId = "CHAT_" + UUID.randomUUID().toString().substring(0, 8);
        Map<String, Object> chat = new HashMap<>();
        chat.put("chatId", chatId);
        chat.put("participants", Arrays.asList(phone1, phone2));
        chat.put("createdAt", LocalDateTime.now().toString());
        
        // Get chat name from other participant
        Map<String, String> user1 = getUser(phone1);
        Map<String, String> user2 = getUser(phone2);
        String chatName = (user1 != null ? user1.get("name") : phone1) + " & " + 
                         (user2 != null ? user2.get("name") : phone2);
        chat.put("chatName", chatName);
        
        chats.put(chatId, chat);
        messages.put(chatId, new ArrayList<>());
        saveChats();
        saveMessages();
        
        System.out.println("Chat created: " + chatName);
        return chatId;
    }
    
    public List<Map<String, Object>> getChatsByUser(String phone) {
        List<Map<String, Object>> userChats = new ArrayList<>();
        for (Map<String, Object> chat : chats.values()) {
            @SuppressWarnings("unchecked")
            List<String> participants = (List<String>) chat.get("participants");
            if (participants.contains(phone)) {
                // Get the other participant's name for display
                String otherPhone = participants.get(0).equals(phone) ? participants.get(1) : participants.get(0);
                Map<String, String> otherUser = getUser(otherPhone);
                
                Map<String, Object> chatInfo = new HashMap<>(chat);
                chatInfo.put("displayName", otherUser != null ? otherUser.get("name") : otherPhone);
                chatInfo.put("otherUserPhone", otherPhone);
                
                // Get last message
                List<Map<String, String>> chatMessages = messages.get(chat.get("chatId"));
                if (chatMessages != null && !chatMessages.isEmpty()) {
                    Map<String, String> lastMsg = chatMessages.get(chatMessages.size() - 1);
                    chatInfo.put("lastMessage", lastMsg.get("content"));
                    chatInfo.put("lastMessageTime", lastMsg.get("timestamp"));
                }
                
                userChats.add(chatInfo);
            }
        }
        return userChats;
    }
    
    public String findChatBetweenUsers(String phone1, String phone2) {
        for (Map.Entry<String, Map<String, Object>> entry : chats.entrySet()) {
            @SuppressWarnings("unchecked")
            List<String> participants = (List<String>) entry.getValue().get("participants");
            if (participants.contains(phone1) && participants.contains(phone2)) {
                return entry.getKey();
            }
        }
        return null;
    }
    
    // ==================== MESSAGE OPERATIONS ====================
    
    public String saveMessage(String chatId, String senderPhone, String senderName, String content, String messageType) {
        String messageId = "MSG_" + UUID.randomUUID().toString().substring(0, 8);
        
        Map<String, String> message = new HashMap<>();
        message.put("messageId", messageId);
        message.put("chatId", chatId);
        message.put("senderPhone", senderPhone);
        message.put("senderName", senderName);
        message.put("content", content);
        message.put("messageType", messageType);
        message.put("timestamp", LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm")));
        message.put("fullTimestamp", LocalDateTime.now().toString());
        message.put("isRead", "false");
        
        List<Map<String, String>> chatMessages = messages.computeIfAbsent(chatId, k -> new ArrayList<>());
        chatMessages.add(message);
        saveMessages();
        
        System.out.println("Message saved: " + content.substring(0, Math.min(30, content.length())) + "... from " + senderName);
        return messageId;
    }
    
    public List<Map<String, String>> getMessages(String chatId) {
        return messages.getOrDefault(chatId, new ArrayList<>());
    }
    
    public List<Map<String, String>> getRecentMessages(String chatId, int limit) {
        List<Map<String, String>> chatMessages = messages.getOrDefault(chatId, new ArrayList<>());
        int start = Math.max(0, chatMessages.size() - limit);
        return new ArrayList<>(chatMessages.subList(start, chatMessages.size()));
    }
    
    private int getTotalMessages() {
        return messages.values().stream().mapToInt(List::size).sum();
    }
    
    // ==================== FILE PERSISTENCE ====================
    
    private void loadUsers() throws IOException {
        Path path = Paths.get(DB_FOLDER, USERS_FILE);
        if (Files.exists(path)) {
            String content = new String(Files.readAllBytes(path));
            users = parseUsersJson(content);
        }
    }
    
    private void saveUsers() {
        try {
            String json = usersToJson();
            Files.write(Paths.get(DB_FOLDER, USERS_FILE), json.getBytes());
        } catch (IOException e) {
            System.err.println("Error saving users: " + e.getMessage());
        }
    }
    
    private void loadChats() throws IOException {
        Path path = Paths.get(DB_FOLDER, CHATS_FILE);
        if (Files.exists(path)) {
            String content = new String(Files.readAllBytes(path));
            chats = parseChatsJson(content);
        }
    }
    
    private void saveChats() {
        try {
            String json = chatsToJson();
            Files.write(Paths.get(DB_FOLDER, CHATS_FILE), json.getBytes());
        } catch (IOException e) {
            System.err.println("Error saving chats: " + e.getMessage());
        }
    }
    
    private void loadMessages() throws IOException {
        Path path = Paths.get(DB_FOLDER, MESSAGES_FILE);
        if (Files.exists(path)) {
            String content = new String(Files.readAllBytes(path));
            messages = parseMessagesJson(content);
        }
    }
    
    private void saveMessages() {
        try {
            String json = messagesToJson();
            Files.write(Paths.get(DB_FOLDER, MESSAGES_FILE), json.getBytes());
        } catch (IOException e) {
            System.err.println("Error saving messages: " + e.getMessage());
        }
    }
    
    private void loadSessions() throws IOException {
        Path path = Paths.get(DB_FOLDER, SESSIONS_FILE);
        if (Files.exists(path)) {
            String content = new String(Files.readAllBytes(path));
            sessions = parseSessionsJson(content);
        }
    }
    
    private void saveSessions() {
        try {
            String json = sessionsToJson();
            Files.write(Paths.get(DB_FOLDER, SESSIONS_FILE), json.getBytes());
        } catch (IOException e) {
            System.err.println("Error saving sessions: " + e.getMessage());
        }
    }
    
    // ==================== JSON SERIALIZATION ====================
    
    private String usersToJson() {
        StringBuilder sb = new StringBuilder("{\n");
        int i = 0;
        for (Map.Entry<String, Map<String, String>> entry : users.entrySet()) {
            if (i > 0) sb.append(",\n");
            sb.append("  \"").append(entry.getKey()).append("\": {");
            int j = 0;
            for (Map.Entry<String, String> field : entry.getValue().entrySet()) {
                if (j > 0) sb.append(", ");
                sb.append("\"").append(field.getKey()).append("\": \"")
                  .append(escapeJson(field.getValue())).append("\"");
                j++;
            }
            sb.append("}");
            i++;
        }
        sb.append("\n}");
        return sb.toString();
    }
    
    private Map<String, Map<String, String>> parseUsersJson(String json) {
        Map<String, Map<String, String>> result = new ConcurrentHashMap<>();
        // Simple JSON parsing for user objects
        json = json.trim();
        if (json.startsWith("{") && json.endsWith("}")) {
            json = json.substring(1, json.length() - 1).trim();
            String[] entries = json.split("\\},");
            for (String entry : entries) {
                entry = entry.trim();
                if (entry.isEmpty()) continue;
                
                int colonPos = entry.indexOf(":");
                if (colonPos > 0) {
                    String key = entry.substring(0, colonPos).trim().replace("\"", "");
                    String value = entry.substring(colonPos + 1).trim();
                    if (!value.endsWith("}")) value += "}";
                    
                    Map<String, String> userData = parseSimpleObject(value);
                    if (!userData.isEmpty()) {
                        result.put(key, userData);
                    }
                }
            }
        }
        return result;
    }
    
    private Map<String, String> parseSimpleObject(String json) {
        Map<String, String> result = new HashMap<>();
        json = json.trim();
        if (json.startsWith("{")) json = json.substring(1);
        if (json.endsWith("}")) json = json.substring(0, json.length() - 1);
        
        String[] pairs = json.split(",(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)");
        for (String pair : pairs) {
            pair = pair.trim();
            int colonPos = pair.indexOf(":");
            if (colonPos > 0) {
                String key = pair.substring(0, colonPos).trim().replace("\"", "");
                String value = pair.substring(colonPos + 1).trim().replace("\"", "");
                result.put(key, value);
            }
        }
        return result;
    }
    
    private String chatsToJson() {
        StringBuilder sb = new StringBuilder("{\n");
        int i = 0;
        for (Map.Entry<String, Map<String, Object>> entry : chats.entrySet()) {
            if (i > 0) sb.append(",\n");
            sb.append("  \"").append(entry.getKey()).append("\": {");
            int j = 0;
            for (Map.Entry<String, Object> field : entry.getValue().entrySet()) {
                if (j > 0) sb.append(", ");
                sb.append("\"").append(field.getKey()).append("\": ");
                if (field.getValue() instanceof List) {
                    sb.append("[");
                    @SuppressWarnings("unchecked")
                    List<String> list = (List<String>) field.getValue();
                    sb.append(list.stream().map(s -> "\"" + s + "\"").collect(Collectors.joining(", ")));
                    sb.append("]");
                } else {
                    sb.append("\"").append(escapeJson(String.valueOf(field.getValue()))).append("\"");
                }
                j++;
            }
            sb.append("}");
            i++;
        }
        sb.append("\n}");
        return sb.toString();
    }
    
    private Map<String, Map<String, Object>> parseChatsJson(String json) {
        Map<String, Map<String, Object>> result = new ConcurrentHashMap<>();
        // Simplified parsing - in production use a proper JSON library
        json = json.trim();
        if (json.startsWith("{") && json.endsWith("}")) {
            // Parse each chat entry
            int braceCount = 0;
            int start = -1;
            String currentKey = null;
            
            for (int i = 0; i < json.length(); i++) {
                char c = json.charAt(i);
                if (c == '{') {
                    braceCount++;
                    if (braceCount == 2) start = i;
                } else if (c == '}') {
                    braceCount--;
                    if (braceCount == 1 && start > 0 && currentKey != null) {
                        String chatJson = json.substring(start, i + 1);
                        Map<String, Object> chatData = parseChatObject(chatJson);
                        result.put(currentKey, chatData);
                        currentKey = null;
                        start = -1;
                    }
                } else if (c == '"' && braceCount == 1) {
                    int endQuote = json.indexOf('"', i + 1);
                    if (endQuote > i) {
                        String possibleKey = json.substring(i + 1, endQuote);
                        if (json.charAt(endQuote + 1) == ':' || 
                            json.substring(endQuote + 1).trim().startsWith(":")) {
                            currentKey = possibleKey;
                        }
                        i = endQuote;
                    }
                }
            }
        }
        return result;
    }
    
    private Map<String, Object> parseChatObject(String json) {
        Map<String, Object> result = new HashMap<>();
        json = json.trim();
        if (json.startsWith("{")) json = json.substring(1);
        if (json.endsWith("}")) json = json.substring(0, json.length() - 1);
        
        // Handle participants array specially
        int participantsStart = json.indexOf("\"participants\"");
        if (participantsStart >= 0) {
            int arrayStart = json.indexOf("[", participantsStart);
            int arrayEnd = json.indexOf("]", arrayStart);
            if (arrayStart >= 0 && arrayEnd > arrayStart) {
                String arrayContent = json.substring(arrayStart + 1, arrayEnd);
                List<String> participants = new ArrayList<>();
                String[] parts = arrayContent.split(",");
                for (String part : parts) {
                    participants.add(part.trim().replace("\"", ""));
                }
                result.put("participants", participants);
            }
        }
        
        // Parse other fields
        String[] simpleFields = {"chatId", "createdAt", "chatName"};
        for (String field : simpleFields) {
            int fieldStart = json.indexOf("\"" + field + "\"");
            if (fieldStart >= 0) {
                int colonPos = json.indexOf(":", fieldStart);
                int valueStart = json.indexOf("\"", colonPos);
                int valueEnd = json.indexOf("\"", valueStart + 1);
                if (valueStart >= 0 && valueEnd > valueStart) {
                    result.put(field, json.substring(valueStart + 1, valueEnd));
                }
            }
        }
        
        return result;
    }
    
    private String messagesToJson() {
        StringBuilder sb = new StringBuilder("{\n");
        int i = 0;
        for (Map.Entry<String, List<Map<String, String>>> entry : messages.entrySet()) {
            if (i > 0) sb.append(",\n");
            sb.append("  \"").append(entry.getKey()).append("\": [\n");
            int j = 0;
            for (Map<String, String> msg : entry.getValue()) {
                if (j > 0) sb.append(",\n");
                sb.append("    {");
                int k = 0;
                for (Map.Entry<String, String> field : msg.entrySet()) {
                    if (k > 0) sb.append(", ");
                    sb.append("\"").append(field.getKey()).append("\": \"")
                      .append(escapeJson(field.getValue())).append("\"");
                    k++;
                }
                sb.append("}");
                j++;
            }
            sb.append("\n  ]");
            i++;
        }
        sb.append("\n}");
        return sb.toString();
    }
    
    private Map<String, List<Map<String, String>>> parseMessagesJson(String json) {
        Map<String, List<Map<String, String>>> result = new ConcurrentHashMap<>();
        // Simplified parsing
        json = json.trim();
        if (json.startsWith("{") && json.endsWith("}")) {
            // Find each chat's messages array
            int i = 0;
            while (i < json.length()) {
                int keyStart = json.indexOf("\"CHAT_", i);
                if (keyStart < 0) break;
                
                int keyEnd = json.indexOf("\"", keyStart + 1);
                String chatId = json.substring(keyStart + 1, keyEnd);
                
                int arrayStart = json.indexOf("[", keyEnd);
                int arrayEnd = findMatchingBracket(json, arrayStart);
                
                if (arrayStart >= 0 && arrayEnd > arrayStart) {
                    String arrayJson = json.substring(arrayStart + 1, arrayEnd);
                    List<Map<String, String>> messagesList = parseMessageArray(arrayJson);
                    result.put(chatId, messagesList);
                }
                
                i = arrayEnd + 1;
            }
        }
        return result;
    }
    
    private List<Map<String, String>> parseMessageArray(String json) {
        List<Map<String, String>> result = new ArrayList<>();
        int braceCount = 0;
        int start = -1;
        
        for (int i = 0; i < json.length(); i++) {
            char c = json.charAt(i);
            if (c == '{') {
                if (braceCount == 0) start = i;
                braceCount++;
            } else if (c == '}') {
                braceCount--;
                if (braceCount == 0 && start >= 0) {
                    String msgJson = json.substring(start, i + 1);
                    result.add(parseSimpleObject(msgJson));
                    start = -1;
                }
            }
        }
        return result;
    }
    
    private int findMatchingBracket(String json, int start) {
        int count = 0;
        for (int i = start; i < json.length(); i++) {
            if (json.charAt(i) == '[') count++;
            else if (json.charAt(i) == ']') {
                count--;
                if (count == 0) return i;
            }
        }
        return -1;
    }
    
    private String sessionsToJson() {
        StringBuilder sb = new StringBuilder("{\n");
        int i = 0;
        for (Map.Entry<String, String> entry : sessions.entrySet()) {
            if (i > 0) sb.append(",\n");
            sb.append("  \"").append(entry.getKey()).append("\": \"")
              .append(entry.getValue()).append("\"");
            i++;
        }
        sb.append("\n}");
        return sb.toString();
    }
    
    private Map<String, String> parseSessionsJson(String json) {
        Map<String, String> result = new ConcurrentHashMap<>();
        json = json.trim();
        if (json.startsWith("{") && json.endsWith("}")) {
            json = json.substring(1, json.length() - 1);
            String[] pairs = json.split(",");
            for (String pair : pairs) {
                pair = pair.trim();
                if (pair.isEmpty()) continue;
                String[] kv = pair.split(":");
                if (kv.length == 2) {
                    String key = kv[0].trim().replace("\"", "");
                    String value = kv[1].trim().replace("\"", "");
                    result.put(key, value);
                }
            }
        }
        return result;
    }
    
    private String escapeJson(String value) {
        if (value == null) return "";
        return value.replace("\\", "\\\\")
                   .replace("\"", "\\\"")
                   .replace("\n", "\\n")
                   .replace("\r", "\\r")
                   .replace("\t", "\\t");
    }
}
