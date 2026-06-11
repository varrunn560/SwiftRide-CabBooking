package model;

import com.google.gson.Gson;
import java.util.List;

public class Task {
    private int id;
    private String title;
    private String status;

    public Task(int id, String title, String status) {
        this.id = id;
        this.title = title;
        this.status = status;
    }

    public int getId() { return id; }
    public String getTitle() { return title; }
    public String getStatus() { return status; }

    public String toJson() {
        return new Gson().toJson(this);
    }

    public static String toJson(List<Task> list) {
        return new Gson().toJson(list);
    }
}
