package DAY6;

import com.sun.net.httpserver.*;
import org.bson.Document;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * REST API Handler for Chat Operations using MongoDB
 */
public class ChatAPIHandler {
    private final ChatRepository chatRepository;
    
    public ChatAPIHandler() {
        this.chatRepository = new ChatRepository();
        // No default data - users register themselves
    }
    
    // ==================== MESSAGE HANDLERS ====================
    
    public HttpHandler createMessageHandler() {
        return exchange -> {
            addCorsHeaders(exchange);
            
            if ("OPTIONS".equals(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(200, -1);
                return;
            }
            
            try {
                if ("POST".equals(exchange.getRequestMethod())) {
                    handleSendMessage(exchange);
                } else if ("GET".equals(exchange.getRequestMethod())) {
                    handleGetMessages(exchange);
                } else {
                    sendResponse(exchange, 405, "{\"error\":\"Method not allowed\"}");
                }
            } catch (Exception e) {
                e.printStackTrace();
                sendResponse(exchange, 500, "{\"error\":\"" + e.getMessage() + "\"}");
            }
        };
    }
    
    private void handleSendMessage(HttpExchange exchange) throws IOException {
        String body = readRequestBody(exchange);
        JSONObject json = new JSONObject(body);
        
        String chatId = json.optString("chatId");
        String senderPhone = json.getString("senderPhone");
        String senderName = json.getString("senderName");
        String content = json.getString("content");
        String messageType = json.optString("messageType", "TEXT");
        
        // If no chatId, try to find or create chat
        if (chatId == null || chatId.isEmpty()) {
            String recipientPhone = json.optString("recipientPhone");
            if (recipientPhone != null && !recipientPhone.isEmpty()) {
                chatId = chatRepository.findChatBetweenUsers(senderPhone, recipientPhone);
                if (chatId == null) {
                    chatId = chatRepository.createChat(senderPhone, recipientPhone);
                }
            }
        }
        
        if (chatId == null || chatId.isEmpty()) {
            sendResponse(exchange, 400, "{\"error\":\"Chat ID required\"}");
            return;
        }
        
        String messageId = chatRepository.saveMessage(chatId, senderPhone, senderName, content, messageType);
        
        JSONObject response = new JSONObject();
        response.put("success", true);
        response.put("messageId", messageId);
        response.put("chatId", chatId);
        
        sendResponse(exchange, 200, response.toString());
    }
    
    private void handleGetMessages(HttpExchange exchange) throws IOException {
        String query = exchange.getRequestURI().getQuery();
        String chatId = getQueryParam(query, "chatId");
        
        if (chatId == null) {
            sendResponse(exchange, 400, "{\"error\":\"chatId required\"}");
            return;
        }
        
        List<Document> messages = chatRepository.getRecentMessages(chatId, 100);
        
        JSONArray jsonArray = new JSONArray();
        for (Document msg : messages) {
            JSONObject msgJson = new JSONObject();
            msgJson.put("messageId", msg.getObjectId("_id").toString());
            msgJson.put("chatId", msg.getString("chatId"));
            msgJson.put("senderName", msg.getString("senderName"));
            msgJson.put("senderPhone", msg.getString("senderPhone"));
            msgJson.put("content", msg.getString("content"));
            msgJson.put("messageType", msg.getString("messageType"));
            msgJson.put("timestamp", msg.getString("timestamp"));
            msgJson.put("isRead", msg.getBoolean("isRead"));
            jsonArray.put(msgJson);
        }
        
        JSONObject response = new JSONObject();
        response.put("messages", jsonArray);
        response.put("count", messages.size());
        
        sendResponse(exchange, 200, response.toString());
    }
    
    // ==================== CHAT HANDLERS ====================
    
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
                    sendResponse(exchange, 405, "{\"error\":\"Method not allowed\"}");
                }
            } catch (Exception e) {
                e.printStackTrace();
                sendResponse(exchange, 500, "{\"error\":\"" + e.getMessage() + "\"}");
            }
        };
    }
    
    private void handleCreateChat(HttpExchange exchange) throws IOException {
        String body = readRequestBody(exchange);
        JSONObject json = new JSONObject(body);
        
        String phone1 = json.getString("phone1");
        String phone2 = json.getString("phone2");
        
        String chatId = chatRepository.createChat(phone1, phone2);
        
        JSONObject response = new JSONObject();
        response.put("success", true);
        response.put("chatId", chatId);
        
        sendResponse(exchange, 200, response.toString());
    }
    
    private void handleGetChats(HttpExchange exchange) throws IOException {
        String query = exchange.getRequestURI().getQuery();
        String userPhone = getQueryParam(query, "userPhone");
        
        if (userPhone == null) {
            sendResponse(exchange, 400, "{\"error\":\"userPhone required\"}");
            return;
        }
        
        List<Document> chats = chatRepository.getChatsByParticipant(userPhone);
        
        JSONArray jsonArray = new JSONArray();
        for (Document chat : chats) {
            String chatId = chat.getObjectId("_id").toString();
            
            // Get messages for this chat
            List<Document> messages = chatRepository.getRecentMessages(chatId, 100);
            JSONArray messagesArray = new JSONArray();
            for (Document msg : messages) {
                JSONObject msgJson = new JSONObject();
                msgJson.put("messageId", msg.getObjectId("_id").toString());
                msgJson.put("senderName", msg.getString("senderName"));
                msgJson.put("senderPhone", msg.getString("senderPhone"));
                msgJson.put("content", msg.getString("content"));
                msgJson.put("messageType", msg.getString("messageType"));
                msgJson.put("timestamp", msg.getString("timestamp"));
                messagesArray.put(msgJson);
            }
            
            // Check if it's a group chat
            boolean isGroup = chat.getBoolean("isGroup", false);
            String displayName;
            
            if (isGroup) {
                // For groups, use the group name
                displayName = chat.getString("chatName");
            } else {
                // Get the other participant's name for chat display
                List<String> participants = chat.getList("participants", String.class);
                String otherPhone = participants.stream()
                    .filter(p -> !p.equals(userPhone))
                    .findFirst()
                    .orElse(participants.get(0));
                Document otherUser = chatRepository.getUserByPhone(otherPhone);
                displayName = otherUser != null ? otherUser.getString("name") : otherPhone;
            }
            
            List<String> participants = chat.getList("participants", String.class);
            
            JSONObject chatJson = new JSONObject();
            chatJson.put("ChatId", chatId);
            chatJson.put("ChatName", displayName);
            chatJson.put("ChatMessages", messagesArray);
            chatJson.put("lastMessage", chat.getString("lastMessage"));
            chatJson.put("lastMessageTime", chat.getString("lastMessageTime"));
            chatJson.put("participants", participants);
            chatJson.put("isGroup", isGroup);
            if (isGroup) {
                chatJson.put("groupAdmin", chat.getString("groupAdmin"));
            }
            jsonArray.put(chatJson);
        }
        
        // Return direct array (frontend expects array, not wrapped object)
        sendResponse(exchange, 200, jsonArray.toString());
    }
    
    // ==================== USER HANDLERS ====================
    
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
                    sendResponse(exchange, 405, "{\"error\":\"Method not allowed\"}");
                }
            } catch (Exception e) {
                e.printStackTrace();
                sendResponse(exchange, 500, "{\"error\":\"" + e.getMessage() + "\"}");
            }
        };
    }
    
    private void handleGetUsers(HttpExchange exchange) throws IOException {
        List<Document> users = chatRepository.getAllUsers();
        
        JSONArray jsonArray = new JSONArray();
        for (Document user : users) {
            JSONObject userJson = new JSONObject();
            userJson.put("userName", user.getString("name"));
            userJson.put("userPhone", user.getString("phone"));
            userJson.put("status", user.getString("status"));
            userJson.put("isOnline", user.getBoolean("isOnline"));
            jsonArray.put(userJson);
        }
        
        sendResponse(exchange, 200, jsonArray.toString());
    }
    
    // ==================== AUTH HANDLERS ====================
    
    public HttpHandler createLoginHandler() {
        return exchange -> {
            addCorsHeaders(exchange);
            
            if ("OPTIONS".equals(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(200, -1);
                return;
            }
            
            try {
                if ("POST".equals(exchange.getRequestMethod())) {
                    String body = readRequestBody(exchange);
                    JSONObject json = new JSONObject(body);
                    
                    String username = json.getString("username");
                    String password = json.getString("password");
                    
                    if (chatRepository.authenticateUser(username, password)) {
                        Document user = chatRepository.getUserByName(username);
                        if (user == null) user = chatRepository.getUserByPhone(username);
                        
                        chatRepository.updateUserStatus(user.getString("phone"), true);
                        
                        JSONObject response = new JSONObject();
                        response.put("success", true);
                        response.put("sessionId", java.util.UUID.randomUUID().toString());
                        
                        JSONObject userJson = new JSONObject();
                        userJson.put("userName", user.getString("name"));
                        userJson.put("userPhone", user.getString("phone"));
                        userJson.put("status", user.getString("status"));
                        response.put("user", userJson);
                        
                        sendResponse(exchange, 200, response.toString());
                    } else {
                        sendResponse(exchange, 401, "{\"success\":false,\"error\":\"Invalid credentials\"}");
                    }
                } else {
                    sendResponse(exchange, 405, "{\"error\":\"Method not allowed\"}");
                }
            } catch (Exception e) {
                e.printStackTrace();
                sendResponse(exchange, 500, "{\"error\":\"" + e.getMessage() + "\"}");
            }
        };
    }
    
    public HttpHandler createLogoutHandler() {
        return exchange -> {
            addCorsHeaders(exchange);
            
            if ("OPTIONS".equals(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(200, -1);
                return;
            }
            
            sendResponse(exchange, 200, "{\"success\":true,\"message\":\"Logged out\"}");
        };
    }
    
    public HttpHandler createRegisterHandler() {
        return exchange -> {
            addCorsHeaders(exchange);
            
            if ("OPTIONS".equals(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(200, -1);
                return;
            }
            
            try {
                if ("POST".equals(exchange.getRequestMethod())) {
                    String body = readRequestBody(exchange);
                    JSONObject json = new JSONObject(body);
                    
                    String username = json.getString("username");
                    String password = json.getString("password");
                    String phone = json.getString("phone");
                    
                    // Check if user already exists
                    if (chatRepository.getUserByName(username) != null) {
                        sendResponse(exchange, 400, "{\"success\":false,\"error\":\"Username already exists\"}");
                        return;
                    }
                    if (chatRepository.getUserByPhone(phone) != null) {
                        sendResponse(exchange, 400, "{\"success\":false,\"error\":\"Phone number already registered\"}");
                        return;
                    }
                    
                    // Create user
                    String userId = chatRepository.createUser(username, phone, password, "Hey there! I'm using WhatsApp");
                    
                    // Create chats with users who have this phone in contacts
                    chatRepository.onUserRegistered(phone);
                    
                    JSONObject response = new JSONObject();
                    response.put("success", true);
                    response.put("userId", userId);
                    response.put("message", "Registration successful");
                    
                    sendResponse(exchange, 200, response.toString());
                } else {
                    sendResponse(exchange, 405, "{\"error\":\"Method not allowed\"}");
                }
            } catch (Exception e) {
                e.printStackTrace();
                sendResponse(exchange, 500, "{\"error\":\"" + e.getMessage() + "\"}");
            }
        };
    }
    
    public HttpHandler createCheckSessionHandler() {
        return exchange -> {
            addCorsHeaders(exchange);
            
            if ("OPTIONS".equals(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(200, -1);
                return;
            }
            
            try {
                // For simplicity, always return valid=true with the session
                // In a real app, you'd validate the session ID against a store
                String query = exchange.getRequestURI().getQuery();
                String sessionId = getQueryParam(query, "sessionId");
                
                if (sessionId != null && !sessionId.isEmpty()) {
                    JSONObject response = new JSONObject();
                    response.put("valid", true);
                    // Return a basic user - frontend will use stored user
                    sendResponse(exchange, 200, response.toString());
                } else {
                    sendResponse(exchange, 200, "{\"valid\":false}");
                }
            } catch (Exception e) {
                sendResponse(exchange, 200, "{\"valid\":false}");
            }
        };
    }
    
    // ==================== UTILITY METHODS ====================
    
    private void addCorsHeaders(HttpExchange exchange) {
        exchange.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().add("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
        exchange.getResponseHeaders().add("Access-Control-Allow-Headers", "Content-Type, Authorization");
        exchange.getResponseHeaders().set("Content-Type", "application/json");
    }
    
    // ==================== GROUP CHAT HANDLER ====================
    
    public HttpHandler createGroupHandler() {
        return exchange -> {
            addCorsHeaders(exchange);
            
            if ("OPTIONS".equals(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(200, -1);
                return;
            }
            
            try {
                String method = exchange.getRequestMethod();
                String query = exchange.getRequestURI().getQuery();
                
                if ("POST".equals(method)) {
                    // Create a new group
                    String body = readRequestBody(exchange);
                    JSONObject json = new JSONObject(body);
                    
                    String groupName = json.getString("groupName");
                    String creatorPhone = json.getString("creatorPhone");
                    JSONArray membersArray = json.getJSONArray("members");
                    
                    List<String> members = new ArrayList<>();
                    for (int i = 0; i < membersArray.length(); i++) {
                        members.add(membersArray.getString(i));
                    }
                    
                    String chatId = chatRepository.createGroupChat(groupName, members, creatorPhone);
                    
                    JSONObject response = new JSONObject();
                    response.put("success", true);
                    response.put("chatId", chatId);
                    response.put("message", "Group created successfully");
                    sendResponse(exchange, 200, response.toString());
                    
                } else if ("GET".equals(method)) {
                    // Get group info and members
                    String chatId = getQueryParam(query, "chatId");
                    
                    if (chatId == null) {
                        sendResponse(exchange, 400, "{\"error\":\"Missing chatId parameter\"}");
                        return;
                    }
                    
                    Document groupInfo = chatRepository.getGroupInfo(chatId);
                    if (groupInfo == null) {
                        sendResponse(exchange, 404, "{\"error\":\"Group not found\"}");
                        return;
                    }
                    
                    List<Document> members = chatRepository.getGroupMembers(chatId);
                    JSONArray membersArray = new JSONArray();
                    
                    for (Document member : members) {
                        JSONObject memberObj = new JSONObject();
                        memberObj.put("name", member.getString("name"));
                        memberObj.put("phone", member.getString("phone"));
                        memberObj.put("status", member.getString("status"));
                        memberObj.put("isAdmin", member.getString("phone").equals(groupInfo.getString("groupAdmin")));
                        membersArray.put(memberObj);
                    }
                    
                    JSONObject response = new JSONObject();
                    response.put("chatId", chatId);
                    response.put("groupName", groupInfo.getString("chatName"));
                    response.put("groupAdmin", groupInfo.getString("groupAdmin"));
                    response.put("groupProfile", groupInfo.getString("groupProfile"));
                    response.put("members", membersArray);
                    response.put("memberCount", members.size());
                    sendResponse(exchange, 200, response.toString());
                    
                } else if ("PUT".equals(method)) {
                    // Handle different PUT operations
                    String body = readRequestBody(exchange);
                    JSONObject json = new JSONObject(body);
                    
                    String action = json.optString("action", "addMember");
                    String chatId = json.getString("chatId");
                    String adminPhone = json.getString("adminPhone");
                    
                    if ("updateName".equals(action)) {
                        // Update group name
                        String newName = json.getString("newName");
                        boolean updated = chatRepository.updateGroupName(chatId, newName, adminPhone);
                        
                        JSONObject response = new JSONObject();
                        response.put("success", updated);
                        response.put("message", updated ? "Group name updated" : "Failed to update name (not admin)");
                        sendResponse(exchange, updated ? 200 : 400, response.toString());
                        
                    } else if ("updateProfile".equals(action)) {
                        // Update group profile
                        String profileUrl = json.getString("profileUrl");
                        boolean updated = chatRepository.updateGroupProfile(chatId, profileUrl, adminPhone);
                        
                        JSONObject response = new JSONObject();
                        response.put("success", updated);
                        response.put("message", updated ? "Group profile updated" : "Failed to update profile (not admin)");
                        sendResponse(exchange, updated ? 200 : 400, response.toString());
                        
                    } else {
                        // Add member to group (default)
                        String memberPhone = json.getString("memberPhone");
                        System.out.println("Adding member: " + memberPhone + " to chat: " + chatId + " by admin: " + adminPhone);
                        boolean added = chatRepository.addMemberToGroup(chatId, memberPhone, adminPhone);
                        System.out.println("Add member result: " + added);
                        
                        JSONObject response = new JSONObject();
                        response.put("success", added);
                        response.put("message", added ? "Member added" : "Failed to add member (not admin or invalid chat)");
                        sendResponse(exchange, added ? 200 : 400, response.toString());
                    }
                    
                } else if ("DELETE".equals(method)) {
                    // Remove member from group
                    String chatId = getQueryParam(query, "chatId");
                    String memberPhone = getQueryParam(query, "memberPhone");
                    String adminPhone = getQueryParam(query, "adminPhone");
                    
                    boolean removed = chatRepository.removeMemberFromGroup(chatId, memberPhone, adminPhone);
                    
                    JSONObject response = new JSONObject();
                    response.put("success", removed);
                    response.put("message", removed ? "Member removed" : "Failed to remove member");
                    sendResponse(exchange, removed ? 200 : 400, response.toString());
                    
                } else {
                    sendResponse(exchange, 405, "{\"error\":\"Method not allowed\"}");
                }
            } catch (Exception e) {
                e.printStackTrace();
                sendResponse(exchange, 500, "{\"error\":\"" + e.getMessage() + "\"}");
            }
        };
    }
    
    // ==================== CONTACTS HANDLER ====================
    
    public HttpHandler createContactsHandler() {
        return exchange -> {
            addCorsHeaders(exchange);
            
            if ("OPTIONS".equals(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(200, -1);
                return;
            }
            
            try {
                String method = exchange.getRequestMethod();
                String query = exchange.getRequestURI().getQuery();
                
                if ("GET".equals(method)) {
                    // Get contacts for a user
                    String userPhone = getQueryParam(query, "userPhone");
                    
                    if (userPhone == null) {
                        sendResponse(exchange, 400, "{\"error\":\"Missing userPhone parameter\"}");
                        return;
                    }
                    
                    List<Document> contacts = chatRepository.getContactsByUser(userPhone);
                    JSONArray contactsArray = new JSONArray();
                    
                    for (Document contact : contacts) {
                        JSONObject contactObj = new JSONObject();
                        contactObj.put("contactPhone", contact.getString("contactPhone"));
                        contactObj.put("contactName", contact.getString("contactName"));
                        contactObj.put("isRegistered", contact.getBoolean("isRegistered", false));
                        if (contact.containsKey("contactDisplayName")) {
                            contactObj.put("contactDisplayName", contact.getString("contactDisplayName"));
                        }
                        if (contact.containsKey("contactStatus")) {
                            contactObj.put("contactStatus", contact.getString("contactStatus"));
                        }
                        contactsArray.put(contactObj);
                    }
                    
                    JSONObject response = new JSONObject();
                    response.put("contacts", contactsArray);
                    sendResponse(exchange, 200, response.toString());
                    
                } else if ("POST".equals(method)) {
                    // Add a new contact
                    String body = readRequestBody(exchange);
                    JSONObject json = new JSONObject(body);
                    
                    String userPhone = json.getString("userPhone");
                    String contactPhone = json.getString("contactPhone");
                    String contactName = json.getString("contactName");
                    
                    // Validate input
                    if (userPhone.equals(contactPhone)) {
                        sendResponse(exchange, 400, "{\"success\":false,\"error\":\"Cannot add yourself as a contact\"}");
                        return;
                    }
                    
                    boolean added = chatRepository.addContact(userPhone, contactPhone, contactName);
                    
                    if (added) {
                        // Check if contact is registered
                        Document contactUser = chatRepository.getUserByPhone(contactPhone);
                        JSONObject response = new JSONObject();
                        response.put("success", true);
                        response.put("message", "Contact added successfully");
                        response.put("isRegistered", contactUser != null);
                        if (contactUser != null) {
                            response.put("chatCreated", true);
                        }
                        sendResponse(exchange, 200, response.toString());
                    } else {
                        sendResponse(exchange, 400, "{\"success\":false,\"error\":\"Contact already exists\"}");
                    }
                    
                } else if ("DELETE".equals(method)) {
                    // Remove a contact
                    String userPhone = getQueryParam(query, "userPhone");
                    String contactPhone = getQueryParam(query, "contactPhone");
                    
                    if (userPhone == null || contactPhone == null) {
                        sendResponse(exchange, 400, "{\"error\":\"Missing required parameters\"}");
                        return;
                    }
                    
                    boolean removed = chatRepository.removeContact(userPhone, contactPhone);
                    
                    JSONObject response = new JSONObject();
                    response.put("success", removed);
                    response.put("message", removed ? "Contact removed" : "Contact not found");
                    sendResponse(exchange, 200, response.toString());
                    
                } else {
                    sendResponse(exchange, 405, "{\"error\":\"Method not allowed\"}");
                }
            } catch (Exception e) {
                e.printStackTrace();
                sendResponse(exchange, 500, "{\"error\":\"" + e.getMessage() + "\"}");
            }
        };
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
}
