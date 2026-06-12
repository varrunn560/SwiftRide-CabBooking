package model;

import com.google.gson.Gson;

public class ApiResponse {
    private boolean success;
    private String message;
    private String error;
    private String role;
    private Double balance;
    private String route;
    private Double distance;
    private Double fare;

    // Standard constructor
    public ApiResponse(boolean success) {
        this.success = success;
    }

    // Constructor with message and error details
    public ApiResponse(boolean success, String message, String error) {
        this.success = success;
        this.message = message;
        this.error = error;
    }

    // Constructor for auth login response
    public ApiResponse(boolean success, String role) {
        this.success = success;
        this.role = role;
    }

    // Constructor for wallet balance response
    public ApiResponse(boolean success, double balance) {
        this.success = success;
        this.balance = balance;
    }

    // Constructor for route booking preview response
    public ApiResponse(boolean success, String route, double distance, double fare) {
        this.success = success;
        this.route = route;
        this.distance = distance;
        this.fare = fare;
    }

    public boolean isSuccess() {
        return success;
    }

    public String getMessage() {
        return message;
    }

    public String getError() {
        return error;
    }

    public String getRole() {
        return role;
    }

    public Double getBalance() {
        return balance;
    }

    public String getRoute() {
        return route;
    }

    public Double getDistance() {
        return distance;
    }

    public Double getFare() {
        return fare;
    }

    public String toJson() {
        return new Gson().toJson(this);
    }
}
