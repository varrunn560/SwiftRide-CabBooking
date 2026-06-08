package model;

public class Complaint {
    private int userId;
    private String description;

    public Complaint(int userId, String description) {
        this.userId = userId;
        this.description = description;
    }

    public int getUserId() {
        return userId;
    }

    public String getDescription() {
        return description;
    }
}
