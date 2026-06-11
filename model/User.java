package model;

import com.google.gson.Gson;


public class User {
    private int id;
    private String name;
    private String email;
    private transient String password;
    private String role;
    private String phone;
    private String licenseNo;
    private double balance;
    private String time;


    public User(String name, String email, String password, String role) {
        this(name, email, password, role, null, null);
    }

    public User(String name, String email, String password, String role, String phone) {
        this(name, email, password, role, phone, null);
    }

    public User(String name, String email, String password, String role, String phone, String licenseNo) {
        this.name = name;
        this.email = email;
        this.password = password;
        this.role = role;
        this.phone = phone;
        this.licenseNo = licenseNo;
        this.balance = 500.00; // Default startup balance
    }

    public User(int id, String name, String email, String password, String role, String phone, String licenseNo) {
        this(id, name, email, password, role, phone, licenseNo, 500.00);
    }

    public User(int id, String name, String email, String password, String role, String phone, String licenseNo, double balance) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.password = password;
        this.role = role;
        this.phone = phone;
        this.licenseNo = licenseNo;
        this.balance = balance;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getPassword() {
        return password;
    }

    public String getRole() {
        return role;
    }

    public String getPhone() {
        return phone;
    }

    public String getLicenseNo() {
        return licenseNo;
    }

    public double getBalance() {
        return balance;
    }

    public void setBalance(double balance) {
        this.balance = balance;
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

    public static User fromJson(String json) {
        return new Gson().fromJson(json, User.class);
    }

    public static String toJson(java.util.List<User> list) {
        return new Gson().toJson(list);
    }
}
