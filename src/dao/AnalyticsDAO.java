package dao;

import db.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Data Access Object for analytics / reporting queries.
 * Reads from analytics views created in schema_update.sql.
 */
public class AnalyticsDAO {

    /**
     * Returns most-booked routes ordered by confirmed bookings descending.
     * Each entry: { route_id, source, destination, bus_name, confirmed_bookings }
     */
    public List<Map<String, Object>> getMostBookedRoutes() throws SQLException {
        String sql = "SELECT route_id, source, destination, bus_name, fare, " +
                "confirmed_bookings, cancelled_bookings, total_bookings " +
                "FROM vw_route_demand ORDER BY confirmed_bookings DESC LIMIT 10";

        return executeQuery(sql);
    }

    /**
     * Returns per-route seat occupancy percentages.
     * Each entry: { route_id, source, destination, bus_name, total_seats,
     * booked_seats, occupancy_pct }
     */
    public List<Map<String, Object>> getSeatOccupancy() throws SQLException {
        String sql = "SELECT route_id, source, destination, bus_name, " +
                "total_seats, booked_seats, occupancy_pct " +
                "FROM vw_seat_occupancy ORDER BY occupancy_pct DESC";

        return executeQuery(sql);
    }

    /**
     * Returns booking counts grouped by date (last 30 days).
     * Each entry: { booking_day, total_bookings }
     */
    public List<Map<String, Object>> getPeakBookingDays() throws SQLException {
        String sql = "SELECT booking_day, total_bookings " +
                "FROM vw_peak_days " +
                "WHERE booking_day >= CURDATE() - INTERVAL 30 DAY " +
                "ORDER BY booking_day ASC";

        return executeQuery(sql);
    }

    /**
     * Returns summary stats: total users, total bookings, total revenue estimate.
     */
    public Map<String, Object> getSummaryStats() throws SQLException {
        String sql = "SELECT " +
                "(SELECT COUNT(*) FROM users WHERE role='USER') AS total_users, " +
                "(SELECT COUNT(*) FROM bookings WHERE status='CONFIRMED') AS confirmed_bookings, " +
                "(SELECT COUNT(*) FROM bookings WHERE status='CANCELLED') AS cancelled_bookings, " +
                "(SELECT COALESCE(SUM(r.fare),0) FROM bookings b " +
                "  JOIN routes r ON b.route_id=r.route_id WHERE b.status='CONFIRMED') AS total_revenue";

        List<Map<String, Object>> rows = executeQuery(sql);
        return rows.isEmpty() ? new LinkedHashMap<>() : rows.get(0);
    }

    // -------------------------------------------------------
    // Generic query executor
    // -------------------------------------------------------
    private List<Map<String, Object>> executeQuery(String sql) throws SQLException {
        List<Map<String, Object>> results = new ArrayList<>();
        Connection conn = DBConnection.getConnection();
        Statement stmt = conn.createStatement();
        ResultSet rs = stmt.executeQuery(sql);
        ResultSetMetaData meta = rs.getMetaData();
        int cols = meta.getColumnCount();

        while (rs.next()) {
            Map<String, Object> row = new LinkedHashMap<>();
            for (int i = 1; i <= cols; i++) {
                row.put(meta.getColumnLabel(i), rs.getObject(i));
            }
            results.add(row);
        }
        rs.close();
        stmt.close();
        return results;
    }
}
