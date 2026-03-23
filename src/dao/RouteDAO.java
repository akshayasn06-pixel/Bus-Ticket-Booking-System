package dao;

import db.DBConnection;
import model.Route;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for Route operations.
 * Handles all JDBC SELECT operations for the routes table.
 */
public class RouteDAO {
    
    /**
     * Retrieves all available bus routes.
     * SQL: SELECT * FROM routes ORDER BY route_id
     */
    public List<Route> getAllRoutes() throws SQLException {
        List<Route> routes = new ArrayList<>();
        String sql = "SELECT * FROM routes ORDER BY route_id";
        
        Connection conn = DBConnection.getConnection();
        Statement stmt = conn.createStatement();
        ResultSet rs = stmt.executeQuery(sql);
        
        while (rs.next()) {
            Route route = new Route(
                rs.getInt("route_id"),
                rs.getString("source"),
                rs.getString("destination"),
                rs.getDouble("distance_km"),
                rs.getDouble("fare"),
                rs.getString("bus_name")
            );
            routes.add(route);
        }
        
        rs.close();
        stmt.close();
        return routes;
    }
    
    /**
     * Retrieves a specific route by its ID.
     * SQL: SELECT * FROM routes WHERE route_id = ?
     */
    public Route getRouteById(int routeId) throws SQLException {
        String sql = "SELECT * FROM routes WHERE route_id = ?";
        
        Connection conn = DBConnection.getConnection();
        PreparedStatement pstmt = conn.prepareStatement(sql);
        pstmt.setInt(1, routeId);
        ResultSet rs = pstmt.executeQuery();
        
        Route route = null;
        if (rs.next()) {
            route = new Route(
                rs.getInt("route_id"),
                rs.getString("source"),
                rs.getString("destination"),
                rs.getDouble("distance_km"),
                rs.getDouble("fare"),
                rs.getString("bus_name")
            );
        }
        
        rs.close();
        pstmt.close();
        return route;
    }
}
