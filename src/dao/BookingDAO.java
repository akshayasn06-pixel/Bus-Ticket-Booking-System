package dao;

import db.DBConnection;
import model.Booking;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for Booking operations.
 * Updated to support user_id and user-bound booking retrieval.
 */
public class BookingDAO {

    private SeatDAO seatDAO = new SeatDAO();

    /**
     * Creates a booking for a web user.
     * Verifies the seat is locked by the requesting user before confirming.
     *
     * @param routeId       Route being booked
     * @param seatId        Seat to book (must be locked by userId)
     * @param passengerName Passenger display name
     * @param userId        Logged-in user id (0 for legacy/console flow)
     * @return booking_id on success, -1 if seat unavailable / not locked by user
     */
    public int createBooking(int routeId, int seatId, String passengerName, int userId) throws SQLException {
        Connection conn = DBConnection.getConnection();

        try {
            conn.setAutoCommit(false);

            // For web flow: seat must already be locked by this user
            boolean seatBooked = (userId > 0)
                    ? seatDAO.bookSeat(seatId, userId) // user-aware atomic book
                    : seatDAO.bookSeat(seatId); // legacy path

            if (!seatBooked) {
                conn.rollback();
                conn.setAutoCommit(true);
                return -1;
            }

            String sql = "INSERT INTO bookings (route_id, seat_id, passenger_name, status, user_id) " +
                    "VALUES (?, ?, ?, 'CONFIRMED', ?)";
            PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            pstmt.setInt(1, routeId);
            pstmt.setInt(2, seatId);
            pstmt.setString(3, passengerName);
            if (userId > 0)
                pstmt.setInt(4, userId);
            else
                pstmt.setNull(4, Types.INTEGER);
            pstmt.executeUpdate();

            ResultSet keys = pstmt.getGeneratedKeys();
            int bookingId = -1;
            if (keys.next())
                bookingId = keys.getInt(1);

            conn.commit();
            conn.setAutoCommit(true);

            keys.close();
            pstmt.close();
            return bookingId;

        } catch (SQLException e) {
            conn.rollback();
            conn.setAutoCommit(true);
            throw e;
        }
    }

    /**
     * Legacy: creates a booking without a user_id (backward compatible with console
     * app).
     */
    public int createBooking(int routeId, int seatId, String passengerName) throws SQLException {
        return createBooking(routeId, seatId, passengerName, 0);
    }

    /**
     * Cancels a booking. The seat is released regardless of which user cancels
     * (admin can cancel any booking; user should only cancel their own — enforced
     * in servlet).
     */
    public boolean cancelBooking(int bookingId) throws SQLException {
        Connection conn = DBConnection.getConnection();

        try {
            conn.setAutoCommit(false);

            Booking booking = getBookingById(bookingId);
            if (booking == null || !"CONFIRMED".equals(booking.getStatus())) {
                conn.rollback();
                conn.setAutoCommit(true);
                return false;
            }

            String sql = "UPDATE bookings SET status = 'CANCELLED' WHERE booking_id = ? AND status = 'CONFIRMED'";
            PreparedStatement pstmt = conn.prepareStatement(sql);
            pstmt.setInt(1, bookingId);
            int rows = pstmt.executeUpdate();
            pstmt.close();

            if (rows == 0) {
                conn.rollback();
                conn.setAutoCommit(true);
                return false;
            }

            seatDAO.releaseSeat(booking.getSeatId());

            conn.commit();
            conn.setAutoCommit(true);
            return true;

        } catch (SQLException e) {
            conn.rollback();
            conn.setAutoCommit(true);
            throw e;
        }
    }

    /**
     * Retrieves a booking by its ID.
     */
    public Booking getBookingById(int bookingId) throws SQLException {
        String sql = "SELECT * FROM bookings WHERE booking_id = ?";

        Connection conn = DBConnection.getConnection();
        PreparedStatement pstmt = conn.prepareStatement(sql);
        pstmt.setInt(1, bookingId);
        ResultSet rs = pstmt.executeQuery();

        Booking booking = null;
        if (rs.next())
            booking = mapRow(rs);

        rs.close();
        pstmt.close();
        return booking;
    }

    /**
     * Retrieves all bookings for a specific user (for "My Bookings" page).
     */
    public List<Booking> getBookingsByUser(int userId) throws SQLException {
        List<Booking> bookings = new ArrayList<>();
        String sql = "SELECT b.*, r.source, r.destination, r.bus_name, r.fare, " +
                "s.seat_number " +
                "FROM bookings b " +
                "JOIN routes r ON b.route_id = r.route_id " +
                "JOIN seats  s ON b.seat_id  = s.seat_id " +
                "WHERE b.user_id = ? " +
                "ORDER BY b.booking_date DESC";

        Connection conn = DBConnection.getConnection();
        PreparedStatement pstmt = conn.prepareStatement(sql);
        pstmt.setInt(1, userId);
        ResultSet rs = pstmt.executeQuery();

        while (rs.next()) {
            Booking b = mapRow(rs);
            // Extra fields for display (stored on the booking object via extended toString)
            b.setPassengerName(b.getPassengerName()); // already set
            bookings.add(b);
        }

        rs.close();
        pstmt.close();
        return bookings;
    }

    /**
     * Retrieves all confirmed bookings (admin view).
     */
    public List<Booking> getAllActiveBookings() throws SQLException {
        List<Booking> bookings = new ArrayList<>();
        String sql = "SELECT * FROM bookings WHERE status = 'CONFIRMED' ORDER BY booking_id";

        Connection conn = DBConnection.getConnection();
        Statement stmt = conn.createStatement();
        ResultSet rs = stmt.executeQuery(sql);

        while (rs.next())
            bookings.add(mapRow(rs));

        rs.close();
        stmt.close();
        return bookings;
    }

    // -------------------------------------------------------
    // Helper
    // -------------------------------------------------------
    private Booking mapRow(ResultSet rs) throws SQLException {
        return new Booking(
                rs.getInt("booking_id"),
                rs.getInt("route_id"),
                rs.getInt("seat_id"),
                rs.getString("passenger_name"),
                rs.getTimestamp("booking_date"),
                rs.getString("status"));
    }
}
