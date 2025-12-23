package DAY6;

import java.time.LocalDateTime;

public class Message {
    public String MessageId;
    public String MessageContent;
    public String MessageType;
    public String MessageStatus;
    public LocalDateTime MessageCreatedAt;
    public LocalDateTime MessageDeletedAt;

    public Message(String MessageId, String MessageContent, String MessageType, String MessageStatus, LocalDateTime MessageCreatedAt, LocalDateTime MessageDeletedAt) {
        this.MessageId = MessageId;
        this.MessageContent = MessageContent;
        this.MessageType = MessageType;
        this.MessageStatus = MessageStatus;
        this.MessageCreatedAt = MessageCreatedAt;
        this.MessageDeletedAt = MessageDeletedAt;
    }
}
