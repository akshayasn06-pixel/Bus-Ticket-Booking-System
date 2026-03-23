package db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Singleton JDBC Connection utility for MySQL database.
 */
public class DBConnection {

    private static final String URL = "jdbc:mysql://localhost:3306/bus_booking_system";
    private static final String USER = "root";
    private static final String PASSWORD = "root"; // Update with your MySQL password

    private static Connection connection;

    // Private constructor to prevent instantiation
    private DBConnection() {
    }

    /**
     * Returns a singleton database connection.
     */
    public static Connection getConnection() throws SQLException {
        if (connection == null || connection.isClosed()) {
            try {
                Class.forName("com.mysql.cj.jdbc.Driver");
                connection = DriverManager.getConnection(URL, USER, PASSWORD);
                System.out.println("[DB] Connected to MySQL successfully.");
            } catch (ClassNotFoundException e) {
                throw new SQLException("MySQL JDBC Driver not found.", e);
            }
        }
        return connection;
    }

    /**
     * Closes the database connection.
     */
    public static void closeConnection() {
        if (connection != null) {
            try {
                connection.close();
                System.out.println("[DB] Connection closed.");
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }
}
