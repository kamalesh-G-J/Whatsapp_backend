package DAY6;

import java.time.LocalDate;

public class TestCompilation {
    public static void main(String[] args) {
        System.out.println("Testing compilation of all backend classes...");
        
        // Test User creation
        User user = new User("Test", "+123", LocalDate.now(), "Male", "Bio", "pic.jpg");
        System.out.println("User created: " + user.userName);
        
        // Test WhatsApp service
        WhatsAppService service = new WhatsAppService();
        System.out.println("WhatsApp service created");
        
        // Test controller
        WhatsAppController controller = new WhatsAppController();
        System.out.println("Controller created");
        
        System.out.println("All classes compiled successfully!");
    }
}
