package model;

import java.sql.Timestamp;

/**
 * Model class representing a seat on a bus.
 * Extended with seat-locking fields for concurrent booking prevention.
 */
public class Seat {

    private int seatId;
    private int routeId;
    private int seatNumber;
    private boolean isBooked;

    // Seat-locking fields (NEW)
    private boolean isLocked;
    private int lockedBy; // user_id of the user who locked
    private Timestamp lockTime; // when the lock was acquired

    // Default constructor
    public Seat() {
    }

    // Constructor for backward compatibility (old code without locking)
    public Seat(int seatId, int routeId, int seatNumber, boolean isBooked) {
        this.seatId = seatId;
        this.routeId = routeId;
        this.seatNumber = seatNumber;
        this.isBooked = isBooked;
        this.isLocked = false;
        this.lockedBy = 0;
        this.lockTime = null;
    }

    // Full constructor including locking fields
    public Seat(int seatId, int routeId, int seatNumber,
            boolean isBooked, boolean isLocked, int lockedBy, Timestamp lockTime) {
        this.seatId = seatId;
        this.routeId = routeId;
        this.seatNumber = seatNumber;
        this.isBooked = isBooked;
        this.isLocked = isLocked;
        this.lockedBy = lockedBy;
        this.lockTime = lockTime;
    }

    // Getters and Setters
    public int getSeatId() {
        return seatId;
    }

    public void setSeatId(int seatId) {
        this.seatId = seatId;
    }

    public int getRouteId() {
        return routeId;
    }

    public void setRouteId(int routeId) {
        this.routeId = routeId;
    }

    public int getSeatNumber() {
        return seatNumber;
    }

    public void setSeatNumber(int seatNumber) {
        this.seatNumber = seatNumber;
    }

    public boolean isBooked() {
        return isBooked;
    }

    public void setBooked(boolean booked) {
        this.isBooked = booked;
    }

    public boolean isLocked() {
        return isLocked;
    }

    public void setLocked(boolean locked) {
        this.isLocked = locked;
    }

    public int getLockedBy() {
        return lockedBy;
    }

    public void setLockedBy(int lockedBy) {
        this.lockedBy = lockedBy;
    }

    public Timestamp getLockTime() {
        return lockTime;
    }

    public void setLockTime(Timestamp t) {
        this.lockTime = t;
    }

    /**
     * Computes the display status: AVAILABLE, LOCKED, BOOKED.
     * Used by the frontend seat map.
     */
    public String getStatus() {
        if (isBooked)
            return "BOOKED";
        if (isLocked)
            return "LOCKED";
        return "AVAILABLE";
    }

    @Override
    public String toString() {
        return String.format("Seat %-3d [%s]", seatNumber, getStatus());
    }
}
