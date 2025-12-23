package DAY6;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-Memory Chat Storage - Works without MongoDB dependencies
 * Messages persist during runtime
 */
public class InMemoryChatStorage {
    private static InMemoryChatStorage instance;
    
    // Storage maps
    private Map<String, List<ChatMessage>> messagesByChat;
    private Map<String, Map<String, Object>> chats;
    private Map<String, Map<String, Object>> users;
    
    private InMemoryChatStorage() {
        messagesByChat = new ConcurrentHashMap<>();
        chats = new ConcurrentHashMap<>();
        users = new ConcurrentHashMap<>();
        initializeDefaultUsers();
    }
    
    public static InMemoryChatStorage getInstance() {
        if (instance == null) {
            synchronized (InMemoryChatStorage.class) {
                if (instance == null) {
                    instance = new InMemoryChatStorage();
                }
            }
        }
        return instance;
    }
    
    private void initializeDefaultUsers() {
        // Create default users
        addUser("9845631270", "Chandramuhilan", "Hello there!", "chandra.jpg");
        addUser("824785125", "Anbu", "Hey!", "anbu.jpg");
        addUser("9994781357", "Charlie", "Hi all!", "charlie.jpg");
        
        // Create default chats
        createChat("CHAT_1", "Chandramuhilan & Anbu", 
                   Arrays.asList("9845631270", "824785125"), "INDIVIDUAL");
        createChat("CHAT_2", "Chandramuhilan & Charlie", 
                   Arrays.asList("9845631270", "9994781357"), "INDIVIDUAL");
        createChat("CHAT_3", "Anbu & Charlie", 
                   Arrays.asList("824785125", "9994781357"), "INDIVIDUAL");
        
        // Add some sample messages
        saveMessage(new ChatMessage("MSG_1", "CHAT_1", "Anbu", "824785125", 
                   "Hey Chandra! How are you?", "TEXT", LocalDateTime.now().minusMinutes(10), null));
        saveMessage(new ChatMessage("MSG_2", "CHAT_1", "Chandramuhilan", "9845631270", 
                   "I'm doing great! Working on this chat app.", "TEXT", LocalDateTime.now().minusMinutes(5), null));
        saveMessage(new ChatMessage("MSG_3", "CHAT_2", "Charlie", "9994781357", 
                   "Hello Chandra!", "TEXT", LocalDateTime.now().minusMinutes(3), null));
    }
    
    public void addUser(String phone, String name, String bio, String profilePic) {
        Map<String, Object> user = new HashMap<>();
        user.put("phone", phone);
        user.put("name", name);
        user.put("bio", bio);
        user.put("profilePic", profilePic);
        users.put(phone, user);
    }
    
    public Map<String, Object> getUser(String phone) {
        return users.get(phone);
    }
    
    public List<Map<String, Object>> getAllUsers() {
        return new ArrayList<>(users.values());
    }
    
    // Chat methods
    public void createChat(String chatId, String chatName, List<String> participants, String chatType) {
        Map<String, Object> chat = new HashMap<>();
        chat.put("chatId", chatId);
        chat.put("chatName", chatName);
        chat.put("participants", participants);
        chat.put("chatType", chatType);
        chat.put("createdAt", LocalDateTime.now().toString());
        chat.put("isArchived", false);
        chat.put("isMuted", false);
        chats.put(chatId, chat);
        messagesByChat.put(chatId, Collections.synchronizedList(new ArrayList<>()));
        System.out.println("Chat created: " + chatName);
    }
    
    public Map<String, Object> getChat(String chatId) {
        return chats.get(chatId);
    }
    
    public List<Map<String, Object>> getChatsByParticipant(String userPhone) {
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> chat : chats.values()) {
            @SuppressWarnings("unchecked")
            List<String> participants = (List<String>) chat.get("participants");
            if (participants != null && participants.contains(userPhone)) {
                result.add(chat);
            }
        }
        return result;
    }
    
    // Message methods
    public String saveMessage(ChatMessage message) {
        String chatId = message.getChatId();
        if (!messagesByChat.containsKey(chatId)) {
            messagesByChat.put(chatId, Collections.synchronizedList(new ArrayList<>()));
        }
        messagesByChat.get(chatId).add(message);
        System.out.println("Message saved: " + message.getContent() + " from " + message.getSenderName());
        return message.getMessageId();
    }
    
    public List<ChatMessage> getMessagesByChat(String chatId) {
        List<ChatMessage> messages = messagesByChat.get(chatId);
        if (messages == null) {
            return new ArrayList<>();
        }
        // Sort by timestamp
        List<ChatMessage> sorted = new ArrayList<>(messages);
        sorted.sort((a, b) -> a.getTimestamp().compareTo(b.getTimestamp()));
        return sorted;
    }
    
    public List<ChatMessage> getRecentMessages(String chatId, int limit) {
        List<ChatMessage> all = getMessagesByChat(chatId);
        if (all.size() <= limit) {
            return all;
        }
        return all.subList(all.size() - limit, all.size());
    }
    
    public void archiveChat(String chatId, boolean archive) {
        Map<String, Object> chat = chats.get(chatId);
        if (chat != null) {
            chat.put("isArchived", archive);
        }
    }
    
    public void muteChat(String chatId, boolean mute) {
        Map<String, Object> chat = chats.get(chatId);
        if (chat != null) {
            chat.put("isMuted", mute);
        }
    }
    
    public void deleteMessage(String chatId, String messageId) {
        List<ChatMessage> messages = messagesByChat.get(chatId);
        if (messages != null) {
            messages.removeIf(m -> m.getMessageId().equals(messageId));
        }
    }
}
