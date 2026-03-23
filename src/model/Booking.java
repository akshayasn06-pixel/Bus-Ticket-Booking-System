package model;

import java.sql.Timestamp;

/**
 * Model class representing a booking record.
 */
public class Booking {
    
    private int bookingId;
    private int routeId;
    private int seatId;
    private String passengerName;
    private Timestamp bookingDate;
    private String status;
    
    // Default constructor
    public Booking() {}
    
    // Parameterized constructor
    public Booking(int bookingId, int routeId, int seatId, String passengerName, Timestamp bookingDate, String status) {
        this.bookingId = bookingId;
        this.routeId = routeId;
        this.seatId = seatId;
        this.passengerName = passengerName;
        this.bookingDate = bookingDate;
        this.status = status;
    }
    
    // Getters and Setters
    public int getBookingId() { return bookingId; }
    public void setBookingId(int bookingId) { this.bookingId = bookingId; }
    
    public int getRouteId() { return routeId; }
    public void setRouteId(int routeId) { this.routeId = routeId; }
    
    public int getSeatId() { return seatId; }
    public void setSeatId(int seatId) { this.seatId = seatId; }
    
    public String getPassengerName() { return passengerName; }
    public void setPassengerName(String passengerName) { this.passengerName = passengerName; }
    
    public Timestamp getBookingDate() { return bookingDate; }
    public void setBookingDate(Timestamp bookingDate) { this.bookingDate = bookingDate; }
    
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    
    @Override
    public String toString() {
        return String.format(
            "Booking #%d | Passenger: %s | Route: %d | Seat: %d | Date: %s | Status: %s",
            bookingId, passengerName, routeId, seatId, bookingDate, status
        );
    }
}
