package model;

import com.google.gson.Gson;
import java.util.List;

public class Location {
    private int index;
    private String name;

    public Location(int index, String name) {
        this.index = index;
        this.name = name;
    }

    public int getIndex() { return index; }
    public String getName() { return name; }

    public String toJson() {
        return new Gson().toJson(this);
    }

    public static String toJson(List<Location> list) {
        return new Gson().toJson(list);
    }
}
