package DAY6;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoCursor;
import com.mongodb.client.FindIterable;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Sorts;
import com.mongodb.client.result.DeleteResult;
import com.mongodb.client.result.InsertOneResult;
import org.bson.Document;
import org.bson.conversions.Bson;
import org.bson.types.ObjectId;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Repository class for MongoDB CRUD operations
 * Handles Users, Chats, Messages, and Contacts collections
 */
public class ChatRepository {
    private final MongoDBConnection dbConnection;
    private final MongoCollection<Document> usersCollection;
    private final MongoCollection<Document> chatsCollection;
    private final MongoCollection<Document> messagesCollection;
    private final MongoCollection<Document> contactsCollection;
    
    public ChatRepository() {
        this.dbConnection = MongoDBConnection.getInstance();
        this.usersCollection = dbConnection.getUsersCollection();
        this.chatsCollection = dbConnection.getChatsCollection();
        this.messagesCollection = dbConnection.getMessagesCollection();
        this.contactsCollection = dbConnection.getContactsCollection();
    }
    
    // ==================== USER OPERATIONS ====================
    
    public String createUser(String name, String phone, String password, String status) {
        Document user = new Document()
            .append("name", name)
            .append("phone", phone)
            .append("password", password)
            .append("status", status != null ? status : "Hey there! I am using WhatsApp")
            .append("createdAt", LocalDateTime.now().toString())
            .append("isOnline", false);
        
        InsertOneResult result = usersCollection.insertOne(user);
        String odId = result.getInsertedId().asObjectId().getValue().toString();
        System.out.println("User created: " + name + " (ID: " + odId + ")");
        return odId;
    }
    
    public Document getUserByPhone(String phone) {
        return usersCollection.find(Filters.eq("phone", phone)).first();
    }
    
    public Document getUserByName(String name) {
        return usersCollection.find(Filters.eq("name", name)).first();
    }
    
    public Document getUserById(String odId) {
        return usersCollection.find(Filters.eq("_id", new ObjectId(odId))).first();
    }
    
    public List<Document> getAllUsers() {
        List<Document> users = new ArrayList<>();
        try (MongoCursor<Document> cursor = usersCollection.find().iterator()) {
            while (cursor.hasNext()) {
                users.add(cursor.next());
            }
        }
        return users;
    }
    
    public boolean authenticateUser(String username, String password) {
        Document user = getUserByName(username);
        if (user == null) {
            user = getUserByPhone(username);
        }
        return user != null && password.equals(user.getString("password"));
    }
    
    public void updateUserStatus(String phone, boolean isOnline) {
        usersCollection.updateOne(
            Filters.eq("phone", phone),
            new Document("$set", new Document("isOnline", isOnline))
        );
    }
    
    // ==================== CHAT OPERATIONS ====================
    
    public String createChat(String participant1Phone, String participant2Phone) {
        // Check if chat already exists
        Document existingChat = chatsCollection.find(
            Filters.and(
                Filters.all("participants", Arrays.asList(participant1Phone, participant2Phone))
            )
        ).first();
        
        if (existingChat != null) {
            return existingChat.getObjectId("_id").toString();
        }
        
        // Get user names for chat name
        Document user1 = getUserByPhone(participant1Phone);
        Document user2 = getUserByPhone(participant2Phone);
        String chatName = (user1 != null ? user1.getString("name") : participant1Phone) + " & " +
                         (user2 != null ? user2.getString("name") : participant2Phone);
        
        Document chat = new Document()
            .append("participants", Arrays.asList(participant1Phone, participant2Phone))
            .append("chatName", chatName)
            .append("createdAt", LocalDateTime.now().toString())
            .append("lastMessage", "")
            .append("lastMessageTime", "");
        
        InsertOneResult result = chatsCollection.insertOne(chat);
        String chatId = result.getInsertedId().asObjectId().getValue().toString();
        System.out.println("Chat created: " + chatName + " (ID: " + chatId + ")");
        return chatId;
    }
    
    public Document getChatById(String chatId) {
        return chatsCollection.find(Filters.eq("_id", new ObjectId(chatId))).first();
    }
    
    public List<Document> getChatsByParticipant(String phone) {
        List<Document> chats = new ArrayList<>();
        try (MongoCursor<Document> cursor = chatsCollection.find(
                Filters.in("participants", phone)).iterator()) {
            while (cursor.hasNext()) {
                chats.add(cursor.next());
            }
        }
        return chats;
    }
    
    public String findChatBetweenUsers(String phone1, String phone2) {
        Document chat = chatsCollection.find(
            Filters.and(
                Filters.all("participants", Arrays.asList(phone1, phone2))
            )
        ).first();
        return chat != null ? chat.getObjectId("_id").toString() : null;
    }
    
    public void updateLastMessage(String chatId, String message, String time) {
        chatsCollection.updateOne(
            Filters.eq("_id", new ObjectId(chatId)),
            new Document("$set", new Document()
                .append("lastMessage", message)
                .append("lastMessageTime", time))
        );
    }
    
    // ==================== GROUP CHAT OPERATIONS ====================
    
    public String createGroupChat(String groupName, List<String> participantPhones, String creatorPhone) {
        // Add creator to participants if not already included
        if (!participantPhones.contains(creatorPhone)) {
            participantPhones.add(creatorPhone);
        }
        
        Document groupChat = new Document()
            .append("participants", participantPhones)
            .append("chatName", groupName)
            .append("isGroup", true)
            .append("groupAdmin", creatorPhone)
            .append("createdAt", LocalDateTime.now().toString())
            .append("lastMessage", "Group created")
            .append("lastMessageTime", String.format("%02d:%02d", 
                LocalDateTime.now().getHour(), LocalDateTime.now().getMinute()));
        
        InsertOneResult result = chatsCollection.insertOne(groupChat);
        String chatId = result.getInsertedId().asObjectId().getValue().toString();
        System.out.println("Group chat created: " + groupName + " (ID: " + chatId + ")");
        return chatId;
    }
    
    public boolean addMemberToGroup(String chatId, String memberPhone, String adminPhone) {
        System.out.println("[ChatRepository] addMemberToGroup called - chatId: " + chatId + ", memberPhone: " + memberPhone + ", adminPhone: " + adminPhone);
        Document chat = getChatById(chatId);
        if (chat == null || !chat.getBoolean("isGroup", false)) {
            System.out.println("[ChatRepository] Chat not found or not a group");
            return false;
        }
        
        String groupAdmin = chat.getString("groupAdmin");
        System.out.println("[ChatRepository] Group admin from DB: " + groupAdmin);
        
        // Check if requester is admin
        if (!adminPhone.equals(groupAdmin)) {
            System.out.println("[ChatRepository] Admin check failed - requester is not admin");
            return false;
        }
        
        chatsCollection.updateOne(
            Filters.eq("_id", new ObjectId(chatId)),
            new Document("$addToSet", new Document("participants", memberPhone))
        );
        System.out.println("[ChatRepository] Member added successfully");
        return true;
    }
    
    public boolean removeMemberFromGroup(String chatId, String memberPhone, String adminPhone) {
        Document chat = getChatById(chatId);
        if (chat == null || !chat.getBoolean("isGroup", false)) {
            return false;
        }
        
        // Check if requester is admin or the member themselves
        if (!adminPhone.equals(chat.getString("groupAdmin")) && !adminPhone.equals(memberPhone)) {
            return false;
        }
        
        chatsCollection.updateOne(
            Filters.eq("_id", new ObjectId(chatId)),
            new Document("$pull", new Document("participants", memberPhone))
        );
        return true;
    }
    
    public List<Document> getGroupMembers(String chatId) {
        Document chat = getChatById(chatId);
        if (chat == null) {
            return new ArrayList<>();
        }
        
        List<String> participantPhones = chat.getList("participants", String.class);
        List<Document> members = new ArrayList<>();
        
        for (String phone : participantPhones) {
            Document user = getUserByPhone(phone);
            if (user != null) {
                members.add(user);
            }
        }
        return members;
    }
    
    public boolean updateGroupName(String chatId, String newName, String adminPhone) {
        Document chat = getChatById(chatId);
        if (chat == null || !chat.getBoolean("isGroup", false)) {
            return false;
        }
        
        // Check if requester is admin
        if (!adminPhone.equals(chat.getString("groupAdmin"))) {
            return false;
        }
        
        chatsCollection.updateOne(
            Filters.eq("_id", new ObjectId(chatId)),
            new Document("$set", new Document("chatName", newName))
        );
        return true;
    }
    
    public boolean updateGroupProfile(String chatId, String profileUrl, String adminPhone) {
        Document chat = getChatById(chatId);
        if (chat == null || !chat.getBoolean("isGroup", false)) {
            return false;
        }
        
        // Check if requester is admin
        if (!adminPhone.equals(chat.getString("groupAdmin"))) {
            return false;
        }
        
        chatsCollection.updateOne(
            Filters.eq("_id", new ObjectId(chatId)),
            new Document("$set", new Document("groupProfile", profileUrl))
        );
        return true;
    }
    
    public Document getGroupInfo(String chatId) {
        Document chat = getChatById(chatId);
        if (chat == null || !chat.getBoolean("isGroup", false)) {
            return null;
        }
        return chat;
    }

    // ==================== MESSAGE OPERATIONS ====================
    
    public String saveMessage(String chatId, String senderPhone, String senderName, 
                             String content, String messageType) {
        String timestamp = LocalDateTime.now().toString();
        String timeStr = LocalDateTime.now().getHour() + ":" + 
                        String.format("%02d", LocalDateTime.now().getMinute());
        
        Document message = new Document()
            .append("chatId", chatId)
            .append("senderPhone", senderPhone)
            .append("senderName", senderName)
            .append("content", content)
            .append("messageType", messageType != null ? messageType : "TEXT")
            .append("timestamp", timeStr)
            .append("fullTimestamp", timestamp)
            .append("isRead", false);
        
        InsertOneResult result = messagesCollection.insertOne(message);
        String messageId = result.getInsertedId().asObjectId().getValue().toString();
        
        // Update last message in chat
        updateLastMessage(chatId, content, timeStr);
        
        System.out.println("Message saved: " + content.substring(0, Math.min(30, content.length())) + "...");
        return messageId;
    }
    
    public List<Document> getMessagesByChat(String chatId) {
        List<Document> messages = new ArrayList<>();
        try (MongoCursor<Document> cursor = messagesCollection
                .find(Filters.eq("chatId", chatId))
                .sort(Sorts.ascending("fullTimestamp"))
                .iterator()) {
            while (cursor.hasNext()) {
                messages.add(cursor.next());
            }
        }
        return messages;
    }
    
    public List<Document> getRecentMessages(String chatId, int limit) {
        List<Document> messages = new ArrayList<>();
        try (MongoCursor<Document> cursor = messagesCollection
                .find(Filters.eq("chatId", chatId))
                .sort(Sorts.descending("fullTimestamp"))
                .limit(limit)
                .iterator()) {
            while (cursor.hasNext()) {
                messages.add(cursor.next());
            }
        }
        // Reverse to get chronological order
        java.util.Collections.reverse(messages);
        return messages;
    }
    
    public void markMessageAsRead(String messageId) {
        messagesCollection.updateOne(
            Filters.eq("_id", new ObjectId(messageId)),
            new Document("$set", new Document("isRead", true))
        );
    }
    
    // ==================== CONTACTS OPERATIONS ====================
    
    public boolean addContact(String userPhone, String contactPhone, String contactName) {
        // Check if contact already exists
        Document existingContact = contactsCollection.find(
            Filters.and(
                Filters.eq("userPhone", userPhone),
                Filters.eq("contactPhone", contactPhone)
            )
        ).first();
        
        if (existingContact != null) {
            return false; // Contact already exists
        }
        
        // Check if the contact is a registered user
        Document contactUser = getUserByPhone(contactPhone);
        boolean isRegistered = contactUser != null;
        
        Document contact = new Document()
            .append("userPhone", userPhone)
            .append("contactPhone", contactPhone)
            .append("contactName", contactName)
            .append("isRegistered", isRegistered)
            .append("addedAt", new java.util.Date());
        
        contactsCollection.insertOne(contact);
        
        // If contact is registered, create a chat between them if it doesn't exist
        if (isRegistered) {
            createChatIfNotExists(userPhone, contactPhone);
        }
        
        return true;
    }
    
    public List<Document> getContactsByUser(String userPhone) {
        List<Document> contacts = new ArrayList<>();
        FindIterable<Document> results = contactsCollection.find(
            Filters.eq("userPhone", userPhone)
        );
        
        for (Document doc : results) {
            // Check if contact is now registered
            String contactPhone = doc.getString("contactPhone");
            Document contactUser = getUserByPhone(contactPhone);
            boolean isRegistered = contactUser != null;
            
            // Update registration status if changed
            if (isRegistered != doc.getBoolean("isRegistered", false)) {
                contactsCollection.updateOne(
                    Filters.eq("_id", doc.getObjectId("_id")),
                    new Document("$set", new Document("isRegistered", isRegistered))
                );
                doc.put("isRegistered", isRegistered);
            }
            
            if (isRegistered && contactUser != null) {
                doc.put("contactDisplayName", contactUser.getString("name"));
                doc.put("contactStatus", contactUser.getString("status"));
            }
            
            contacts.add(doc);
        }
        return contacts;
    }
    
    public boolean removeContact(String userPhone, String contactPhone) {
        DeleteResult result = contactsCollection.deleteOne(
            Filters.and(
                Filters.eq("userPhone", userPhone),
                Filters.eq("contactPhone", contactPhone)
            )
        );
        return result.getDeletedCount() > 0;
    }
    
    private String createChatIfNotExists(String phone1, String phone2) {
        // Check if chat already exists
        Document existingChat = chatsCollection.find(
            Filters.or(
                Filters.and(
                    Filters.eq("participant1", phone1),
                    Filters.eq("participant2", phone2)
                ),
                Filters.and(
                    Filters.eq("participant1", phone2),
                    Filters.eq("participant2", phone1)
                )
            )
        ).first();
        
        if (existingChat != null) {
            return existingChat.getObjectId("_id").toString();
        }
        
        // Create new chat
        return createChat(phone1, phone2);
    }
    
    // Called when a new user registers - creates chats with users who have this phone in contacts
    public void onUserRegistered(String newUserPhone) {
        // Find all contacts that have this phone number
        FindIterable<Document> contactsWithNewUser = contactsCollection.find(
            Filters.eq("contactPhone", newUserPhone)
        );
        
        for (Document contact : contactsWithNewUser) {
            String ownerPhone = contact.getString("userPhone");
            
            // Update contact as registered
            contactsCollection.updateOne(
                Filters.eq("_id", contact.getObjectId("_id")),
                new Document("$set", new Document("isRegistered", true))
            );
            
            // Create chat between the owner and new user
            createChatIfNotExists(ownerPhone, newUserPhone);
        }
    }
    
    // ==================== INITIALIZATION ====================
    
    public void initializeDefaultData() {
        // Check if data already exists
        if (usersCollection.countDocuments() > 0) {
            System.out.println("Default data already exists");
            return;
        }
        
        System.out.println("Initializing default data...");
        
        // Create default users
        createUser("Chandramuhilan", "9845631270", "chandra123", "Building WhatsApp Clone!");
        createUser("Anbu", "824785125", "anbu123", "Hello World!");
        createUser("Charlie", "9994781357", "charlie123", "Available");
        
        // Create default chats
        String chat1 = createChat("9845631270", "824785125");
        String chat2 = createChat("9845631270", "9994781357");
        String chat3 = createChat("824785125", "9994781357");
        
        // Add sample messages
        saveMessage(chat1, "824785125", "Anbu", "Hey Chandra! How are you?", "TEXT");
        saveMessage(chat1, "9845631270", "Chandramuhilan", "I'm doing great! Working on this chat app.", "TEXT");
        saveMessage(chat2, "9994781357", "Charlie", "Hello Chandra!", "TEXT");
        saveMessage(chat3, "824785125", "Anbu", "Hi Charlie!", "TEXT");
        
        System.out.println("Default data initialized successfully!");
    }
}
