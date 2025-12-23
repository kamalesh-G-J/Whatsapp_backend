package DAY6;

import java.time.LocalDateTime;

public class ChatMessage {
    private String messageId;
    private String chatId;
    private String senderName;
    private String senderPhone;
    private String content;
    private String messageType; // TEXT, IMAGE, VIDEO, AUDIO
    private LocalDateTime timestamp;
    private boolean isRead;
    private String mediaUrl;
    
    public ChatMessage(String messageId, String chatId, String senderName, String senderPhone, 
                      String content, String messageType, LocalDateTime timestamp, String mediaUrl) {
        this.messageId = messageId;
        this.chatId = chatId;
        this.senderName = senderName;
        this.senderPhone = senderPhone;
        this.content = content;
        this.messageType = messageType;
        this.timestamp = timestamp;
        this.isRead = false;
        this.mediaUrl = mediaUrl;
    }
    
    // Getters and Setters
    public String getMessageId() { return messageId; }
    public void setMessageId(String messageId) { this.messageId = messageId; }
    
    public String getChatId() { return chatId; }
    public void setChatId(String chatId) { this.chatId = chatId; }
    
    public String getSenderName() { return senderName; }
    public void setSenderName(String senderName) { this.senderName = senderName; }
    
    public String getSenderPhone() { return senderPhone; }
    public void setSenderPhone(String senderPhone) { this.senderPhone = senderPhone; }
    
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    
    public String getMessageType() { return messageType; }
    public void setMessageType(String messageType) { this.messageType = messageType; }
    
    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }
    
    public boolean isRead() { return isRead; }
    public void setRead(boolean read) { isRead = read; }
    
    public String getMediaUrl() { return mediaUrl; }
    public void setMediaUrl(String mediaUrl) { this.mediaUrl = mediaUrl; }
    
    @Override
    public String toString() {
        return "ChatMessage{" +
                "messageId='" + messageId + '\'' +
                ", chatId='" + chatId + '\'' +
                ", senderName='" + senderName + '\'' +
                ", content='" + content + '\'' +
                ", messageType='" + messageType + '\'' +
                ", timestamp=" + timestamp +
                ", isRead=" + isRead +
                '}';
    }
}
