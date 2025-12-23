package DAY6;

import java.time.LocalDateTime;

public class Notification {
    public String NotificationId;
    public String NotificationType;
    public User NotificationSender;
    public LocalDateTime NotificationDateAndTime;

    public Notification(String NotificationId, String NotificationType, User NotificationSender, LocalDateTime NotificationDateAndTime) {
        this.NotificationId = NotificationId;
        this.NotificationType = NotificationType;
        this.NotificationSender = NotificationSender;
        this.NotificationDateAndTime = NotificationDateAndTime;
    }
}
