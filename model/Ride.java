package model;

import com.google.gson.Gson;


public class Ride {
    private int userId;
    private String source;
    private String destination;
    private String route;
    private double distance;
    private double fare;
    private String rideType;
    private int passengers;
    private Long scheduledTime;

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

    public String toJson() {
        return new Gson().toJson(this);
    }

    public static Ride fromJson(String json) {
        return new Gson().fromJson(json, Ride.class);
    }
}
