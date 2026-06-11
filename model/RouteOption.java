package model;

import com.google.gson.Gson;
import java.util.List;

public class RouteOption {
    private String distance;
    private String path;
    private String reason;

    public RouteOption(String distance, String path, String reason) {
        this.distance = distance;
        this.path = path;
        this.reason = reason;
    }

    public String getDistance() { return distance; }
    public String getPath() { return path; }
    public String getReason() { return reason; }

    public String toJson() {
        return new Gson().toJson(this);
    }

    public static String toJson(List<RouteOption> list) {
        return new Gson().toJson(list);
    }
}
