package model;

public class Ride {
    private int userId;
    private String source;
    private String destination;
    private String route;
    private double distance;
    private double fare;
    private String rideType;
    private int passengers;

    public Ride(int userId, String source, String destination, String route, double distance, double fare, String rideType, int passengers) {
        this.userId = userId;
        this.source = source;
        this.destination = destination;
        this.route = route;
        this.distance = distance;
        this.fare = fare;
        this.rideType = rideType;
        this.passengers = passengers;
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
}
