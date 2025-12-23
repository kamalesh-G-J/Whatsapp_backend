package DAY6;

import java.time.LocalDateTime;
import java.util.*;

public class Group {
    public String GroupId;
    public String GroupName;
    public String GroupDescription;
    public List<User> GroupMembers;
    public LocalDateTime GroupCreatedAt;
    public LocalDateTime GroupDeletedAt;

    public Group(String GroupId, String GroupName, String GroupDescription, List<User> GroupMembers, LocalDateTime GroupCreatedAt, LocalDateTime GroupDeletedAt) {
        this.GroupId = GroupId;
        this.GroupName = GroupName;
        this.GroupDescription = GroupDescription;
        this.GroupMembers = GroupMembers;
        this.GroupCreatedAt = GroupCreatedAt;
        this.GroupDeletedAt = GroupDeletedAt;
    }
}
