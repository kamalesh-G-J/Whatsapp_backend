package DAY6;

import java.time.LocalDate;

// Observer Pattern - Concrete Observer
public class User implements Observer {
    public String userName;
    public String userPhone;
    public LocalDate DOB;
    public String Gender;
    public String Bio;
    public String ProfilePic;

    public User(String userName, String userPhone, LocalDate DOB, String Gender, String Bio, String ProfilePic) {
        this.userName = userName;
        this.userPhone = userPhone;
        this.DOB = DOB;
        this.Gender = Gender;
        this.Bio = Bio;
        this.ProfilePic = ProfilePic;
    }
    
    @Override
    public void update(String message) {
        System.out.println(userName + " received notification: " + message);
    }
}
