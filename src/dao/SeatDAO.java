package dao;

import db.DBConnection;
import model.Seat;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for Seat operations.
 * Updated with seat-locking support for concurrent booking prevention.
 */
public class SeatDAO {

    /**
     * Retrieves all seats for a given route (including lock status).
     */
    public List<Seat> getSeatsByRoute(int routeId) throws SQLException {
        List<Seat> seats = new ArrayList<>();
        String sql = "SELECT s.*, " +
                "CASE WHEN s.is_locked = TRUE AND " +
                "  TIMESTAMPDIFF(MINUTE, s.lock_time, NOW()) < 5 THEN TRUE ELSE FALSE END AS active_lock " +
                "FROM seats s WHERE s.route_id = ? ORDER BY s.seat_number";

        Connection conn = DBConnection.getConnection();
        PreparedStatement pstmt = conn.prepareStatement(sql);
        pstmt.setInt(1, routeId);
        ResultSet rs = pstmt.executeQuery();

        while (rs.next()) {
            boolean activeLock = rs.getBoolean("active_lock");
            Seat seat = new Seat(
                    rs.getInt("seat_id"),
                    rs.getInt("route_id"),
                    rs.getInt("seat_number"),
                    rs.getBoolean("is_booked"),
                    activeLock,
                    rs.getObject("locked_by") != null ? rs.getInt("locked_by") : 0,
                    rs.getTimestamp("lock_time"));
            seats.add(seat);
        }

        rs.close();
        pstmt.close();
        return seats;
    }

    /**
     * Retrieves only available (not booked and not locked) seats for a route.
     */
    public List<Seat> getAvailableSeats(int routeId) throws SQLException {
        List<Seat> seats = new ArrayList<>();
        String sql = "SELECT * FROM seats WHERE route_id = ? " +
                "AND is_booked = FALSE " +
                "AND (is_locked = FALSE OR TIMESTAMPDIFF(MINUTE, lock_time, NOW()) >= 5) " +
                "ORDER BY seat_number";

        Connection conn = DBConnection.getConnection();
        PreparedStatement pstmt = conn.prepareStatement(sql);
        pstmt.setInt(1, routeId);
        ResultSet rs = pstmt.executeQuery();

        while (rs.next()) {
            seats.add(new Seat(
                    rs.getInt("seat_id"),
                    rs.getInt("route_id"),
                    rs.getInt("seat_number"),
                    rs.getBoolean("is_booked")));
        }

        rs.close();
        pstmt.close();
        return seats;
    }

    /**
     * Finds a seat by route ID and seat number.
     */
    public Seat getSeatByRouteAndNumber(int routeId, int seatNumber) throws SQLException {
        String sql = "SELECT * FROM seats WHERE route_id = ? AND seat_number = ?";

        Connection conn = DBConnection.getConnection();
        PreparedStatement pstmt = conn.prepareStatement(sql);
        pstmt.setInt(1, routeId);
        pstmt.setInt(2, seatNumber);
        ResultSet rs = pstmt.executeQuery();

        Seat seat = null;
        if (rs.next()) {
            seat = new Seat(
                    rs.getInt("seat_id"),
                    rs.getInt("route_id"),
                    rs.getInt("seat_number"),
                    rs.getBoolean("is_booked"),
                    rs.getBoolean("is_locked"),
                    rs.getObject("locked_by") != null ? rs.getInt("locked_by") : 0,
                    rs.getTimestamp("lock_time"));
        }

        rs.close();
        pstmt.close();
        return seat;
    }

    // -------------------------------------------------------
    // SEAT LOCKING
    // -------------------------------------------------------

    /**
     * Locks a seat for a specific user (5-minute TTL).
     * Atomic: only locks if the seat is NOT booked AND NOT locked (or lock
     * expired).
     *
     * @return true if lock acquired, false if seat is unavailable
     */
    public boolean lockSeat(int seatId, int userId) throws SQLException {
        String sql = "UPDATE seats " +
                "SET is_locked = TRUE, locked_by = ?, lock_time = CURRENT_TIMESTAMP " +
                "WHERE seat_id = ? " +
                "AND is_booked = FALSE " +
                "AND (is_locked = FALSE OR TIMESTAMPDIFF(MINUTE, lock_time, NOW()) >= 5)";

        Connection conn = DBConnection.getConnection();
        PreparedStatement pstmt = conn.prepareStatement(sql);
        pstmt.setInt(1, userId);
        pstmt.setInt(2, seatId);
        int rows = pstmt.executeUpdate();
        pstmt.close();
        return rows > 0;
    }

    /**
     * Unlocks a seat — only the user who locked it can unlock it.
     *
     * @return true if unlock was performed
     */
    public boolean unlockSeat(int seatId, int userId) throws SQLException {
        String sql = "UPDATE seats " +
                "SET is_locked = FALSE, locked_by = NULL, lock_time = NULL " +
                "WHERE seat_id = ? AND locked_by = ? AND is_booked = FALSE";

        Connection conn = DBConnection.getConnection();
        PreparedStatement pstmt = conn.prepareStatement(sql);
        pstmt.setInt(1, seatId);
        pstmt.setInt(2, userId);
        int rows = pstmt.executeUpdate();
        pstmt.close();
        return rows > 0;
    }

    /**
     * Releases all expired locks (older than 5 minutes).
     * Should be called periodically or before seat-map refresh.
     */
    public int releaseExpiredLocks() throws SQLException {
        String sql = "UPDATE seats " +
                "SET is_locked = FALSE, locked_by = NULL, lock_time = NULL " +
                "WHERE is_locked = TRUE AND TIMESTAMPDIFF(MINUTE, lock_time, NOW()) >= 5";

        Connection conn = DBConnection.getConnection();
        Statement stmt = conn.createStatement();
        int rows = stmt.executeUpdate(sql);
        stmt.close();
        return rows;
    }

    // -------------------------------------------------------
    // BOOKING OPERATIONS (used by BookingDAO transactions)
    // -------------------------------------------------------

    /**
     * Books a seat atomically. Checks it is locked by the requesting user
     * and not already booked. Clears the lock as part of booking.
     *
     * @return true if seat was successfully booked
     */
    public boolean bookSeat(int seatId, int userId) throws SQLException {
        String sql = "UPDATE seats " +
                "SET is_booked = TRUE, is_locked = FALSE, locked_by = NULL, lock_time = NULL " +
                "WHERE seat_id = ? AND is_booked = FALSE AND locked_by = ?";

        Connection conn = DBConnection.getConnection();
        PreparedStatement pstmt = conn.prepareStatement(sql);
        pstmt.setInt(1, seatId);
        pstmt.setInt(2, userId);
        int rows = pstmt.executeUpdate();
        pstmt.close();
        return rows > 0;
    }

    /**
     * Legacy bookSeat without user validation (kept for backward compatibility).
     */
    public boolean bookSeat(int seatId) throws SQLException {
        String sql = "UPDATE seats SET is_booked = TRUE, is_locked = FALSE, " +
                "locked_by = NULL, lock_time = NULL " +
                "WHERE seat_id = ? AND is_booked = FALSE";

        Connection conn = DBConnection.getConnection();
        PreparedStatement pstmt = conn.prepareStatement(sql);
        pstmt.setInt(1, seatId);
        int rows = pstmt.executeUpdate();
        pstmt.close();
        return rows > 0;
    }

    /**
     * Releases a booked seat (used during cancellation).
     */
    public void releaseSeat(int seatId) throws SQLException {
        String sql = "UPDATE seats " +
                "SET is_booked = FALSE, is_locked = FALSE, locked_by = NULL, lock_time = NULL " +
                "WHERE seat_id = ?";

        Connection conn = DBConnection.getConnection();
        PreparedStatement pstmt = conn.prepareStatement(sql);
        pstmt.setInt(1, seatId);
        pstmt.executeUpdate();
        pstmt.close();
    }
}
