package DAY6;

import java.time.LocalDateTime;

// Factory Pattern
public class MessageFactory {
    public static Message createMessage(String type, String content, User sender) {
        String messageId = "MSG_" + System.currentTimeMillis();
        return new Message(messageId, content, type, "SENT", LocalDateTime.now(), null);
    }
}
