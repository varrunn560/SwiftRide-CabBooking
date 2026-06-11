package model;

import com.google.gson.Gson;

public class Complaint {
    private int userId;
    private String description;
    private int id;
    private String status;
    private String userEmail;
    private String time;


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

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getUserEmail() {
        return userEmail;
    }

    public void setUserEmail(String userEmail) {
        this.userEmail = userEmail;
    }

    public String getTime() {
        return time;
    }

    public void setTime(String time) {
        this.time = time;
    }

    public String toJson() {
        return new Gson().toJson(this);
    }

    public static Complaint fromJson(String json) {
        return new Gson().fromJson(json, Complaint.class);
    }

    public static String toJson(java.util.List<Complaint> list) {
        return new Gson().toJson(list);
    }
}
