package controllers;

import com.google.gson.Gson;
import dao.SeatDAO;
import model.Seat;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.*;
import java.sql.SQLException;
import java.util.*;
import jakarta.servlet.annotation.MultipartConfig;

/**
 * Manages seat data and seat locking.
 *
 * GET /api/seats?routeId=X → all seats for route (with status)
 * POST /api/seats/lock → lock a seat for current user
 * DELETE /api/seats/lock → unlock a seat
 */

@MultipartConfig
public class SeatServlet extends HttpServlet {

    private final SeatDAO seatDAO = new SeatDAO();
    private final Gson gson = new Gson();

    // -------------------------------------------------------
    // GET /api/seats?routeId=X
    // -------------------------------------------------------
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");

        String routeIdParam = req.getParameter("routeId");
        if (routeIdParam == null) {
            sendError(resp, 400, "routeId parameter required");
            return;
        }

        try {
            int routeId = Integer.parseInt(routeIdParam);
            seatDAO.releaseExpiredLocks(); // clean up before fetching
            List<Seat> seats = seatDAO.getSeatsByRoute(routeId);

            List<Map<String, Object>> result = new ArrayList<>();
            for (Seat s : seats) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("seatId", s.getSeatId());
                m.put("seatNumber", s.getSeatNumber());
                m.put("status", s.getStatus()); // AVAILABLE / LOCKED / BOOKED
                m.put("lockedBy", s.getLockedBy());
                result.add(m);
            }

            resp.getWriter().write(gson.toJson(result));

        } catch (NumberFormatException e) {
            sendError(resp, 400, "Invalid routeId");
        } catch (SQLException e) {
            sendError(resp, 500, e.getMessage());
        }
    }

    // -------------------------------------------------------
    // POST /api/seats/lock — lock a seat
    // -------------------------------------------------------
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");

        // Auth check
        Integer userId = getSessionUserId(req);
        if (userId == null) {
            sendError(resp, 401, "Login required to lock seats");
            return;
        }

        String path = req.getPathInfo(); // /lock
        if (!"/lock".equals(path)) {
            sendError(resp, 404, "Unknown endpoint");
            return;
        }

        String seatIdParam = req.getParameter("seatId");
        if (seatIdParam == null) {
            sendError(resp, 400, "seatId required");
            return;
        }

        try {
            int seatId = Integer.parseInt(seatIdParam);
            boolean locked = seatDAO.lockSeat(seatId, userId);

            if (locked) {
                resp.getWriter().write(gson.toJson(Map.of(
                        "success", true,
                        "message", "Seat locked for 5 minutes",
                        "seatId", seatId)));
            } else {
                resp.setStatus(409);
                resp.getWriter().write(gson.toJson(Map.of(
                        "success", false,
                        "message", "Seat is unavailable (booked or locked by another user)")));
            }
        } catch (NumberFormatException e) {
            sendError(resp, 400, "Invalid seatId");
        } catch (SQLException e) {
            sendError(resp, 500, e.getMessage());
        }
    }

    // -------------------------------------------------------
    // DELETE /api/seats/lock — unlock a seat
    // -------------------------------------------------------
    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");

        Integer userId = getSessionUserId(req);
        if (userId == null) {
            sendError(resp, 401, "Login required");
            return;
        }

        String seatIdParam = req.getParameter("seatId");
        if (seatIdParam == null) {
            sendError(resp, 400, "seatId required");
            return;
        }

        try {
            int seatId = Integer.parseInt(seatIdParam);
            boolean unlocked = seatDAO.unlockSeat(seatId, userId);
            resp.getWriter().write(gson.toJson(Map.of(
                    "success", unlocked,
                    "message", unlocked ? "Seat unlocked" : "Could not unlock seat")));
        } catch (NumberFormatException e) {
            sendError(resp, 400, "Invalid seatId");
        } catch (SQLException e) {
            sendError(resp, 500, e.getMessage());
        }
    }

    // ---------------------------------------------------------
    private Integer getSessionUserId(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        if (session == null)
            return null;
        Object id = session.getAttribute("userId");
        return (id instanceof Integer) ? (Integer) id : null;
    }

    private void sendError(HttpServletResponse resp, int status, String msg) throws IOException {
        resp.setStatus(status);
        resp.getWriter().write(gson.toJson(Map.of("error", msg)));
    }
}
