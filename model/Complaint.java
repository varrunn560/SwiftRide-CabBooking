package model;

import com.google.gson.Gson;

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

    public String toJson() {
        return new Gson().toJson(this);
    }

    public static Complaint fromJson(String json) {
        return new Gson().fromJson(json, Complaint.class);
    }
}
