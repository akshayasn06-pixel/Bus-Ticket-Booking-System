package controllers;

import com.google.gson.Gson;
import dao.AnalyticsDAO;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.*;
import java.sql.SQLException;
import java.util.*;

/**
 * Serves analytics data for the admin dashboard.
 * GET /api/analytics → summary stats
 * GET /api/analytics/routes → most booked routes
 * GET /api/analytics/occupancy → seat occupancy per route
 * GET /api/analytics/peak-days → bookings by day (last 30 days)
 */

public class AnalyticsServlet extends HttpServlet {

    private final AnalyticsDAO analyticsDAO = new AnalyticsDAO();
    private final Gson gson = new Gson();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");

        // Admin-only guard
        HttpSession session = req.getSession(false);
        if (session == null || session.getAttribute("userId") == null) {
            resp.setStatus(401);
            resp.getWriter().write(gson.toJson(Map.of("error", "Login required")));
            return;
        }

        String path = req.getPathInfo(); // null | /routes | /occupancy | /peak-days

        try {
            if ("/routes".equals(path)) {
                resp.getWriter().write(gson.toJson(analyticsDAO.getMostBookedRoutes()));
            } else if ("/occupancy".equals(path)) {
                resp.getWriter().write(gson.toJson(analyticsDAO.getSeatOccupancy()));
            } else if ("/peak-days".equals(path)) {
                resp.getWriter().write(gson.toJson(analyticsDAO.getPeakBookingDays()));
            } else {
                // Default: full summary
                Map<String, Object> summary = new LinkedHashMap<>();
                summary.put("stats", analyticsDAO.getSummaryStats());
                summary.put("routes", analyticsDAO.getMostBookedRoutes());
                summary.put("occupancy", analyticsDAO.getSeatOccupancy());
                summary.put("peakDays", analyticsDAO.getPeakBookingDays());
                resp.getWriter().write(gson.toJson(summary));
            }
        } catch (SQLException e) {
            resp.setStatus(500);
            resp.getWriter().write(gson.toJson(Map.of("error", e.getMessage())));
        }
    }
}
