package DAY6;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.MongoCollection;
import org.bson.Document;

/**
 * MongoDB Connection Manager - Singleton Pattern
 * Manages connection to MongoDB database for WhatsApp clone
 */
public class MongoDBConnection {
    private static MongoDBConnection instance;
    private MongoClient mongoClient;
    private MongoDatabase database;
    private static final String DEFAULT_CONNECTION_STRING = "mongodb://localhost:27017";
    private static final String DEFAULT_DATABASE_NAME = "whatsapp_db";
    private final String connectionString;
    private final String databaseName;
    
    private MongoDBConnection() {
        try {
            connectionString = getEnv("MONGO_URI", getEnv("MONGODB_URI", DEFAULT_CONNECTION_STRING));
            databaseName = getEnv("MONGO_DB", DEFAULT_DATABASE_NAME);
            mongoClient = MongoClients.create(connectionString);
            database = mongoClient.getDatabase(databaseName);
            System.out.println("Connected to MongoDB successfully!");
            System.out.println("MongoDB URI: " + connectionString);
            System.out.println("MongoDB Database: " + databaseName);
            
            // Initialize collections
            initializeCollections();
        } catch (Exception e) {
            System.err.println("Failed to connect to MongoDB: " + e.getMessage());
            throw new RuntimeException("MongoDB connection failed", e);
        }
    }
    
    public static synchronized MongoDBConnection getInstance() {
        if (instance == null) {
            instance = new MongoDBConnection();
        }
        return instance;
    }
    
    private void initializeCollections() {
        // Create collections if they don't exist
        try {
            database.createCollection("users");
            database.createCollection("chats");
            database.createCollection("messages");
            database.createCollection("contacts");
            System.out.println("Collections initialized");
        } catch (Exception e) {
            // Collections may already exist
            System.out.println("Collections already exist or initialized");
        }
    }
    
    public MongoDatabase getDatabase() {
        return database;
    }
    
    public MongoCollection<Document> getCollection(String collectionName) {
        return database.getCollection(collectionName);
    }
    
    public MongoCollection<Document> getUsersCollection() {
        return getCollection("users");
    }
    
    public MongoCollection<Document> getChatsCollection() {
        return getCollection("chats");
    }
    
    public MongoCollection<Document> getMessagesCollection() {
        return getCollection("messages");
    }
    
    public MongoCollection<Document> getContactsCollection() {
        return getCollection("contacts");
    }
    
    public void close() {
        if (mongoClient != null) {
            mongoClient.close();
            System.out.println("MongoDB connection closed");
        }
    }
    
    // Test connection
    public boolean testConnection() {
        try {
            database.runCommand(new Document("ping", 1));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private String getEnv(String key, String fallback) {
        String value = System.getenv(key);
        if (value == null || value.isBlank()) {
            return fallback;
        }
        return value;
    }
}
