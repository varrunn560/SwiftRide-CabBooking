package model;

import com.google.gson.Gson;
import java.util.List;

public class WalletTransaction {
    private int id;
    private double amount;
    private String type;
    private Integer referenceId;
    private String time;

    public WalletTransaction(int id, double amount, String type, Integer referenceId, String time) {
        this.id = id;
        this.amount = amount;
        this.type = type;
        this.referenceId = referenceId;
        this.time = time;
    }

    public int getId() { return id; }
    public double getAmount() { return amount; }
    public String getType() { return type; }
    public Integer getReferenceId() { return referenceId; }
    public String getTime() { return time; }

    public String toJson() {
        return new Gson().toJson(this);
    }

    public static String toJson(List<WalletTransaction> list) {
        return new Gson().toJson(list);
    }
}
