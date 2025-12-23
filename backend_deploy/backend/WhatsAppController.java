package DAY6;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

public class WhatsAppController {
    private WhatsAppService whatsAppService;
    private Map<String, User> users;
    private Map<String, Chat> chats;
    private Map<String, Group> groups;
    
    public WhatsAppController() {
        this.whatsAppService = new WhatsAppService();
        this.users = new HashMap<>();
        this.chats = new HashMap<>();
        this.groups = new HashMap<>();
        initializeUsers();
    }
    
    private void initializeUsers() {
        User user1 = new User("Alice", "+1234567890", LocalDate.of(1990, 1, 1), "Female", "Hello there!", "alice.jpg");
        User user2 = new User("Bob", "+0987654321", LocalDate.of(1985, 5, 15), "Male", "Hey!", "bob.jpg");
        users.put("alice", user1);
        users.put("bob", user2);
        whatsAppService.addObserver(user1);
        whatsAppService.addObserver(user2);
    }
    
    public List<User> getAllUsers() {
        return new ArrayList<>(users.values());
    }
    
    public Chat createChat(String user1Id, String user2Id) {
        User user1 = users.get(user1Id);
        User user2 = users.get(user2Id);
        if (user1 != null && user2 != null) {
            Chat chat = whatsAppService.createChat(user1, user2);
            chats.put(chat.ChatId, chat);
            return chat;
        }
        return null;
    }
    
    public Message sendMessage(String chatId, String content, String type, String senderId) {
        Chat chat = chats.get(chatId);
        User sender = users.get(senderId);
        if (chat != null && sender != null) {
            Message message = MessageFactory.createMessage(type, content, sender);
            chat.ChatMessages.add(message);
            chat.ChatUpdatedAt = LocalDateTime.now();
            return message;
        }
        return null;
    }
    
    public List<Chat> getAllChats() {
        return new ArrayList<>(chats.values());
    }
    
    public Chat getChatById(String chatId) {
        return chats.get(chatId);
    }
    
    public Group createGroup(String groupName, String adminId) {
        User admin = users.get(adminId);
        if (admin != null) {
            Group group = whatsAppService.createGroup(groupName, admin);
            groups.put(group.GroupId, group);
            return group;
        }
        return null;
    }
    
    public List<Group> getAllGroups() {
        return new ArrayList<>(groups.values());
    }
}
