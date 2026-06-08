package util;

public class FareCalculator {
    public static double BIKE_RATE = 7.0;
    public static double AUTO_RATE = 10.0;
    public static double CAB_RATE = 12.0;

    public static double calculateFare(double distance) {
        return distance * CAB_RATE;
    }

    public static double calculateFare(double distance, String rideType) {
        if (rideType.equalsIgnoreCase("BIKE")) {
            return distance * BIKE_RATE;
        }
        if (rideType.equalsIgnoreCase("AUTO")) {
            return distance * AUTO_RATE;
        }
        return distance * CAB_RATE;
    }

    public static double calculateFare(double distance, String rideType, double surge) {
        return calculateFare(distance, rideType) * surge;
    }
}
