package DAY6;

import java.time.LocalDateTime;
import java.util.*;
import org.bson.Document;

public class WhatsAppService {
    private NotificationManager notificationManager;
    private ChatRepository chatRepository;
    
    public WhatsAppService() {
        this.notificationManager = new NotificationManager();
        this.chatRepository = new ChatRepository();
    }
    
    // User can create a chat
    public Chat createChat(User user1, User user2) {
        String chatId = "CHAT_" + System.currentTimeMillis();
        List<User> members = Arrays.asList(user1, user2);
        Chat chat = new Chat(chatId, user1.userName + " & " + user2.userName, "INDIVIDUAL", members, new ArrayList<>(), "ACTIVE", LocalDateTime.now(), LocalDateTime.now(), null);
        
        // Save to MongoDB
        chatRepository.createChat(user1.userPhone, user2.userPhone);
        
        System.out.println("Chat created between " + user1.userName + " and " + user2.userName);
        return chat;
    }
    
    // User can send a message
    public void sendMessage(Chat chat, String content, String type, User sender) {
        Message message = MessageFactory.createMessage(type, content, sender);
        chat.ChatMessages.add(message);
        chat.ChatUpdatedAt = LocalDateTime.now();
        
        // Save message to MongoDB
        chatRepository.saveMessage(chat.ChatId, sender.userPhone, sender.userName, content, type);
        
        notificationManager.notifyObservers(sender.userName + " sent: " + content);
        System.out.println(sender.userName + " sent message: " + content);
    }
    
    // User can create a group
    public Group createGroup(String groupName, User admin) {
        String groupId = "GRP_" + System.currentTimeMillis();
        List<User> members = new ArrayList<>();
        members.add(admin);
        Group group = new Group(groupId, groupName, "Group created by " + admin.userName, members, LocalDateTime.now(), null);
        System.out.println("Group '" + groupName + "' created by " + admin.userName);
        return group;
    }
    
    // User can add members to the group
    public void addMemberToGroup(Group group, User newMember) {
        if (!group.GroupMembers.contains(newMember)) {
            group.GroupMembers.add(newMember);
            System.out.println(newMember.userName + " added to group " + group.GroupName);
        }
    }
    
    // User can make a call
    public Call makeCall(User caller, User receiver, String callType) {
        String callId = "CALL_" + System.currentTimeMillis();
        Call call = new Call(callId, callType, "INITIATED", LocalDateTime.now(), null, null);
        System.out.println(caller.userName + " is calling " + receiver.userName + " (" + callType + ")");
        return call;
    }
    
    // User can mute the chat
    public void muteChat(Chat chat) {
        chat.ChatStatus = "MUTED";
        System.out.println("Chat " + chat.ChatName + " has been muted");
    }
    
    // User can archive the chat
    public void archiveChat(Chat chat) {
        chat.ChatStatus = "ARCHIVED";
        System.out.println("Chat " + chat.ChatName + " has been archived");
    }
    
    // User can backup media
    public void backupMedia(Media media) {
        media.MediaStatus = "BACKED_UP";
        System.out.println("Media " + media.MediaId + " has been backed up");
    }
    
    // User can update profile
    public void updateProfile(User user, String newBio, String newProfilePic) {
        user.Bio = newBio;
        user.ProfilePic = newProfilePic;
        System.out.println(user.userName + " updated their profile");
    }
    
    // Get chat history from MongoDB
    public List<Document> getChatHistory(String chatId) {
        return chatRepository.getMessagesByChat(chatId);
    }
    
    // Get recent messages from a chat
    public List<Document> getRecentMessages(String chatId, int limit) {
        return chatRepository.getRecentMessages(chatId, limit);
    }
    
    // Get all chats for a user
    public List<org.bson.Document> getUserChats(String userPhone) {
        return chatRepository.getChatsByParticipant(userPhone);
    }
    
    public void addObserver(Observer observer) {
        notificationManager.addObserver(observer);
    }
}
