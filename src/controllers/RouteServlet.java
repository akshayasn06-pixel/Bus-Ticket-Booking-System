package controllers;

import com.google.gson.Gson;
import dao.RouteDAO;
import model.Route;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.*;
import java.sql.SQLException;
import java.util.*;

/**
 * Serves route data as JSON.
 * GET /api/routes → all routes
 * GET /api/routes/search → filtered by source and/or destination
 */

public class RouteServlet extends HttpServlet {

    private final RouteDAO routeDAO = new RouteDAO();
    private final Gson gson = new Gson();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");

        String path = req.getPathInfo(); // null | /search

        try {
            if ("/search".equals(path)) {
                handleSearch(req, resp);
            } else {
                handleGetAll(req, resp);
            }
        } catch (SQLException e) {
            resp.setStatus(500);
            resp.getWriter().write(gson.toJson(Map.of("error", e.getMessage())));
        }
    }

    // ---------------------------------------------------------
    private void handleGetAll(HttpServletRequest req, HttpServletResponse resp)
            throws IOException, SQLException {
        List<Route> routes = routeDAO.getAllRoutes();
        resp.getWriter().write(gson.toJson(toJsonList(routes)));
    }

    private void handleSearch(HttpServletRequest req, HttpServletResponse resp)
            throws IOException, SQLException {

        String src = req.getParameter("source");
        String dest = req.getParameter("destination");

        List<Route> all = routeDAO.getAllRoutes();
        List<Map<String, Object>> filtered = new ArrayList<>();

        for (Route r : all) {
            boolean srcMatch = src == null || src.isBlank() ||
                    r.getSource().equalsIgnoreCase(src.trim());
            boolean destMatch = dest == null || dest.isBlank() ||
                    r.getDestination().equalsIgnoreCase(dest.trim());
            if (srcMatch && destMatch)
                filtered.add(routeToMap(r));
        }

        resp.getWriter().write(gson.toJson(filtered));
    }

    // ---------------------------------------------------------
    private List<Map<String, Object>> toJsonList(List<Route> routes) {
        List<Map<String, Object>> list = new ArrayList<>();
        for (Route r : routes)
            list.add(routeToMap(r));
        return list;
    }

    private Map<String, Object> routeToMap(Route r) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("routeId", r.getRouteId());
        m.put("source", r.getSource());
        m.put("destination", r.getDestination());
        m.put("distanceKm", r.getDistanceKm());
        m.put("fare", r.getFare());
        m.put("busName", r.getBusName());
        return m;
    }
}
