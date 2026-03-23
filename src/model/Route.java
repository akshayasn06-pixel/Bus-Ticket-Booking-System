package model;

/**
 * Model class representing a bus route.
 */
public class Route {
    
    private int routeId;
    private String source;
    private String destination;
    private double distanceKm;
    private double fare;
    private String busName;
    
    // Default constructor
    public Route() {}
    
    // Parameterized constructor
    public Route(int routeId, String source, String destination, double distanceKm, double fare, String busName) {
        this.routeId = routeId;
        this.source = source;
        this.destination = destination;
        this.distanceKm = distanceKm;
        this.fare = fare;
        this.busName = busName;
    }
    
    // Getters and Setters
    public int getRouteId() { return routeId; }
    public void setRouteId(int routeId) { this.routeId = routeId; }
    
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
    
    public String getDestination() { return destination; }
    public void setDestination(String destination) { this.destination = destination; }
    
    public double getDistanceKm() { return distanceKm; }
    public void setDistanceKm(double distanceKm) { this.distanceKm = distanceKm; }
    
    public double getFare() { return fare; }
    public void setFare(double fare) { this.fare = fare; }
    
    public String getBusName() { return busName; }
    public void setBusName(String busName) { this.busName = busName; }
    
    @Override
    public String toString() {
        return String.format("| %-8d | %-15s | %-15s | %-10.1f km | Rs.%-8.2f | %-25s |",
                routeId, source, destination, distanceKm, fare, busName);
    }
}
