package DAY6;

import java.time.LocalDateTime;
import java.util.*;

public class Chat {
    public String ChatId;
    public String ChatName;
    public String ChatType;
    public List<User> ChatMembers;
    public List<Message> ChatMessages;
    public String ChatStatus;
    public LocalDateTime ChatCreatedAt;
    public LocalDateTime ChatUpdatedAt;
    public LocalDateTime ChatDeletedAt;

    public Chat(String ChatId, String ChatName, String ChatType, List<User> ChatMembers, List<Message> ChatMessages, String ChatStatus, LocalDateTime ChatCreatedAt, LocalDateTime ChatUpdatedAt, LocalDateTime ChatDeletedAt) {
        this.ChatId = ChatId;
        this.ChatName = ChatName;
        this.ChatType = ChatType;
        this.ChatMembers = ChatMembers;
        this.ChatMessages = ChatMessages;
        this.ChatStatus = ChatStatus;
        this.ChatCreatedAt = ChatCreatedAt;
        this.ChatUpdatedAt = ChatUpdatedAt;
        this.ChatDeletedAt = ChatDeletedAt;
    }
}
