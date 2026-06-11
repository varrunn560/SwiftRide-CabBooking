package model;

import com.google.gson.Gson;
import com.google.gson.annotations.SerializedName;



public class Ride {
    private int userId;
    private String source;
    private String destination;
    private String route;
    private double distance;
    private double fare;
    private String rideType;
    private int passengers;
    private transient Long scheduledTime;

    private int id;
    private String status;
    private String time;
    private String driverEmail;
    private String userEmail;

    @SerializedName("scheduledTime")
    private String scheduledTimeStr;


    public Ride(int userId, String source, String destination, String route, double distance, double fare, String rideType, int passengers) {
        this(userId, source, destination, route, distance, fare, rideType, passengers, null);
    }

    public Ride(int userId, String source, String destination, String route, double distance, double fare, String rideType, int passengers, Long scheduledTime) {
        this.userId = userId;
        this.source = source;
        this.destination = destination;
        this.route = route;
        this.distance = distance;
        this.fare = fare;
        this.rideType = rideType;
        this.passengers = passengers;
        this.scheduledTime = scheduledTime;
    }

    public int getUserId() {
        return userId;
    }

    public String getSource() {
        return source;
    }

    public String getDestination() {
        return destination;
    }

    public String getRoute() {
        return route;
    }

    public double getDistance() {
        return distance;
    }

    public double getFare() {
        return fare;
    }

    public String getRideType() {
        return rideType;
    }

    public int getPassengers() {
        return passengers;
    }

    public Long getScheduledTime() {
        return scheduledTime;
    }

    public void setScheduledTime(Long scheduledTime) {
        this.scheduledTime = scheduledTime;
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

    public String getTime() {
        return time;
    }

    public void setTime(String time) {
        this.time = time;
    }

    public String getDriverEmail() {
        return driverEmail;
    }

    public void setDriverEmail(String driverEmail) {
        this.driverEmail = driverEmail;
    }

    public String getUserEmail() {
        return userEmail;
    }

    public void setUserEmail(String userEmail) {
        this.userEmail = userEmail;
    }

    public String getScheduledTimeStr() {
        return scheduledTimeStr;
    }

    public void setScheduledTimeStr(String scheduledTimeStr) {
        this.scheduledTimeStr = scheduledTimeStr;
    }

    public String toJson() {
        return new Gson().toJson(this);
    }

    public static Ride fromJson(String json) {
        return new Gson().fromJson(json, Ride.class);
    }

    public static String toJson(java.util.List<Ride> list) {
        return new Gson().toJson(list);
    }
}
