package DAY6;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Duration;
import java.util.*;

public class WhatsAppMain {
    public static void main(String[] args) {
        System.out.println("=== WhatsApp Core Functions Demo ===");
        
        // Singleton Pattern
        WhatsAppManager manager = WhatsAppManager.getInstance();
        manager.manageApplication();
        
        // Create WhatsApp service
        WhatsAppService whatsApp = new WhatsAppService();
        
        // Create users
        User chandra = new User("Chandramuhilan", "9845631270", LocalDate.of(2004, 1, 1), "Male", "Hello there!", "chandra.jpg");
        User anbu = new User("Anbu", "824785125", LocalDate.of(2005, 5, 15), "Male", "Hey!", "anbu.jpg");
        User charlie = new User("Charlie", "9994781357", LocalDate.of(1992, 3, 10), "Male", "Hi all!", "charlie.jpg");
        
        // Add users as observers
        whatsApp.addObserver(chandra);
        whatsApp.addObserver(anbu);
        whatsApp.addObserver(charlie);
        
        System.out.println("\n1. Creating Chat:");
        Chat chat = whatsApp.createChat(chandra, anbu);
        
        System.out.println("\n2. Sending Messages:");
        whatsApp.sendMessage(chat, "Hello Bob!", "TEXT", chandra);
        whatsApp.sendMessage(chat, "Hi Alice! How are you?", "TEXT", anbu);
        whatsApp.sendMessage(chat, "photo.jpg", "IMAGE", chandra);
        
        System.out.println("\n3. Creating Group:");
        Group group = whatsApp.createGroup("Friends Group", chandra);
        whatsApp.addMemberToGroup(group, anbu);
        whatsApp.addMemberToGroup(group, charlie);
        
        System.out.println("\n4. Making Calls:");
        Call voiceCall = whatsApp.makeCall(chandra, anbu, "VOICE");
        Call videoCall = whatsApp.makeCall(anbu, charlie, "VIDEO");
        
        System.out.println("\n5. Chat Management:");
        whatsApp.muteChat(chat);
        whatsApp.archiveChat(chat);
        
        System.out.println("\n6. Media Backup:");
        Media media = new Media("MEDIA001", "IMAGE", "UPLOADED");
        whatsApp.backupMedia(media);
        
        System.out.println("\n7. Profile Update:");
        whatsApp.updateProfile(chandra, "Updated bio - Love coding!", "new_alice.jpg");
        
        System.out.println("\n=== Demo Completed ===");
    }
}
