package DAY6;

// Singleton Pattern
public class WhatsAppManager {
    private static WhatsAppManager instance;
    
    private WhatsAppManager() {}
    
    public static WhatsAppManager getInstance() {
        if (instance == null) {
            instance = new WhatsAppManager();
        }
        return instance;
    }
    
    public void manageApplication() {
        System.out.println("WhatsApp Manager is running...");
    }
}
