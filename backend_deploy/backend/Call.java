package DAY6;

import java.time.LocalDateTime;
import java.time.Duration;

public class Call {
    public String CallId;
    public String CallType;
    public String CallStatus;
    public LocalDateTime CallCreatedAt;
    public LocalDateTime CallEndedAt;
    public Duration CallDuration;

    public Call(String CallId, String CallType, String CallStatus, LocalDateTime CallCreatedAt, LocalDateTime CallEndedAt, Duration CallDuration) {
        this.CallId = CallId;
        this.CallType = CallType;
        this.CallStatus = CallStatus;
        this.CallCreatedAt = CallCreatedAt;
        this.CallEndedAt = CallEndedAt;
        this.CallDuration = CallDuration;
    }
}
