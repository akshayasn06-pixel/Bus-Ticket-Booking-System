package app;

import dao.RouteDAO;
import dao.SeatDAO;
import dao.BookingDAO;
import db.DBConnection;
import model.Route;
import model.Seat;
import model.Booking;

import java.sql.SQLException;
import java.util.List;
import java.util.Scanner;

/**
 * Bus Ticket Booking System - Main Console Application
 * 
 * Features:
 * - View all available bus routes
 * - Check seat availability for a route
 * - Book a ticket (with double-booking prevention)
 * - Cancel a booking
 * - View booking details
 */
public class BusTicketBookingApp {

    private static final Scanner scanner = new Scanner(System.in);
    private static final RouteDAO routeDAO = new RouteDAO();
    private static final SeatDAO seatDAO = new SeatDAO();
    private static final BookingDAO bookingDAO = new BookingDAO();

    public static void main(String[] args) {
        System.out.println("╔══════════════════════════════════════════════════════════════╗");
        System.out.println("║          🚌  BUS TICKET BOOKING SYSTEM  🚌                  ║");
        System.out.println("╠══════════════════════════════════════════════════════════════╣");
        System.out.println("║  Welcome! Book your bus tickets conveniently.                ║");
        System.out.println("╚══════════════════════════════════════════════════════════════╝");

        boolean running = true;
        while (running) {
            displayMenu();
            int choice = getIntInput("Enter your choice: ");

            switch (choice) {
                case 1:
                    viewAllRoutes();
                    break;
                case 2:
                    viewSeatAvailability();
                    break;
                case 3:
                    bookTicket();
                    break;
                case 4:
                    cancelBooking();
                    break;
                case 5:
                    viewBookingDetails();
                    break;
                case 6:
                    viewAllBookings();
                    break;
                case 7:
                    running = false;
                    System.out.println("\n✅ Thank you for using Bus Ticket Booking System. Goodbye!");
                    break;
                default:
                    System.out.println("\n❌ Invalid choice. Please enter 1-7.");
            }
        }

        DBConnection.closeConnection();
        scanner.close();
    }

    /**
     * Displays the main menu options.
     */
    private static void displayMenu() {
        System.out.println("\n┌──────────────────────────────────────┐");
        System.out.println("│           MAIN MENU                  │");
        System.out.println("├──────────────────────────────────────┤");
        System.out.println("│  1. View All Routes                  │");
        System.out.println("│  2. View Seat Availability           │");
        System.out.println("│  3. Book a Ticket                    │");
        System.out.println("│  4. Cancel a Booking                 │");
        System.out.println("│  5. View Booking Details             │");
        System.out.println("│  6. View All Active Bookings         │");
        System.out.println("│  7. Exit                             │");
        System.out.println("└──────────────────────────────────────┘");
    }

    /**
     * MODULE 1: View All Routes
     * Displays all available bus routes from the database.
     */
    private static void viewAllRoutes() {
        System.out.println(
                "\n═══════════════════════════════════════════════════════════════════════════════════════════════════");
        System.out.println("                                    AVAILABLE BUS ROUTES");
        System.out.println(
                "═══════════════════════════════════════════════════════════════════════════════════════════════════");

        try {
            List<Route> routes = routeDAO.getAllRoutes();
            if (routes.isEmpty()) {
                System.out.println("  No routes available.");
                return;
            }

            System.out.printf("| %-8s | %-15s | %-15s | %-13s | %-10s | %-25s |%n",
                    "Route ID", "Source", "Destination", "Distance", "Fare", "Bus Name");
            System.out.println(
                    "─────────────────────────────────────────────────────────────────────────────────────────────────");

            for (Route route : routes) {
                System.out.println(route);
            }
            System.out.println(
                    "═══════════════════════════════════════════════════════════════════════════════════════════════════");

        } catch (SQLException e) {
            System.out.println("❌ Error fetching routes: " + e.getMessage());
        }
    }

    /**
     * MODULE 2: View Seat Availability
     * Displays a visual seat map showing available and booked seats.
     */
    private static void viewSeatAvailability() {
        System.out.println("\n══════════════════════════════════════════");
        System.out.println("           SEAT AVAILABILITY");
        System.out.println("══════════════════════════════════════════");

        try {
            // Show routes first
            List<Route> routes = routeDAO.getAllRoutes();
            for (Route route : routes) {
                System.out.printf("  Route %d: %s → %s (%s)%n",
                        route.getRouteId(), route.getSource(), route.getDestination(), route.getBusName());
            }

            int routeId = getIntInput("\nEnter Route ID: ");
            Route route = routeDAO.getRouteById(routeId);

            if (route == null) {
                System.out.println("❌ Route not found.");
                return;
            }

            System.out.printf("%n🚌 %s → %s (%s)%n", route.getSource(), route.getDestination(), route.getBusName());
            System.out.println("──────────────────────────────────────────");

            List<Seat> allSeats = seatDAO.getSeatsByRoute(routeId);
            List<Seat> availableSeats = seatDAO.getAvailableSeats(routeId);

            System.out.println("\n  SEAT MAP  ([ ] = Available, [X] = Booked)");
            System.out.println("  ─────────────────────────────────────────");

            // Display seats in a grid (4 seats per row, like a bus)
            int count = 0;
            System.out.print("  ");
            for (Seat seat : allSeats) {
                if (seat.isBooked()) {
                    System.out.printf("[X %-2d] ", seat.getSeatNumber());
                } else {
                    System.out.printf("[ %-2d ] ", seat.getSeatNumber());
                }
                count++;
                if (count % 4 == 2) {
                    System.out.print("  "); // Aisle gap
                }
                if (count % 4 == 0) {
                    System.out.println();
                    System.out.print("  ");
                }
            }
            System.out.println();

            System.out.printf("%n  Total Seats: %d | Available: %d | Booked: %d%n",
                    allSeats.size(), availableSeats.size(), allSeats.size() - availableSeats.size());
            System.out.println("══════════════════════════════════════════");

        } catch (SQLException e) {
            System.out.println("❌ Error fetching seat data: " + e.getMessage());
        }
    }

    /**
     * MODULE 3: Book a Ticket
     * Allows user to select a route, choose a seat, and book it.
     * Prevents double booking using atomic SQL update.
     */
    private static void bookTicket() {
        System.out.println("\n══════════════════════════════════════════");
        System.out.println("            BOOK A TICKET");
        System.out.println("══════════════════════════════════════════");

        try {
            // Show available routes
            List<Route> routes = routeDAO.getAllRoutes();
            for (Route route : routes) {
                System.out.printf("  Route %d: %s → %s | Fare: Rs.%.2f%n",
                        route.getRouteId(), route.getSource(), route.getDestination(), route.getFare());
            }

            int routeId = getIntInput("\nEnter Route ID: ");
            Route route = routeDAO.getRouteById(routeId);

            if (route == null) {
                System.out.println("❌ Invalid Route ID.");
                return;
            }

            // Show available seats
            List<Seat> availableSeats = seatDAO.getAvailableSeats(routeId);
            if (availableSeats.isEmpty()) {
                System.out.println("❌ Sorry! No seats available on this route.");
                return;
            }

            System.out.printf("%n🚌 %s → %s (%s)%n", route.getSource(), route.getDestination(), route.getBusName());
            System.out.print("  Available seats: ");
            for (Seat seat : availableSeats) {
                System.out.printf("%d ", seat.getSeatNumber());
            }
            System.out.println();

            int seatNumber = getIntInput("Enter Seat Number: ");

            // Find the seat
            Seat selectedSeat = seatDAO.getSeatByRouteAndNumber(routeId, seatNumber);
            if (selectedSeat == null) {
                System.out.println("❌ Invalid seat number.");
                return;
            }

            if (selectedSeat.isBooked()) {
                System.out.println("❌ Seat " + seatNumber + " is already booked! Please choose another seat.");
                return;
            }

            System.out.print("Enter Passenger Name: ");
            String passengerName = scanner.nextLine().trim();
            if (passengerName.isEmpty()) {
                System.out.println("❌ Passenger name cannot be empty.");
                return;
            }

            // Confirm booking
            System.out.println("\n── Booking Summary ──────────────────────");
            System.out.printf("  Route    : %s → %s%n", route.getSource(), route.getDestination());
            System.out.printf("  Bus      : %s%n", route.getBusName());
            System.out.printf("  Seat No  : %d%n", seatNumber);
            System.out.printf("  Passenger: %s%n", passengerName);
            System.out.printf("  Fare     : Rs.%.2f%n", route.getFare());
            System.out.println("─────────────────────────────────────────");

            System.out.print("Confirm booking? (Y/N): ");
            String confirm = scanner.nextLine().trim().toUpperCase();

            if (!"Y".equals(confirm)) {
                System.out.println("  Booking cancelled by user.");
                return;
            }

            // Create booking (with double-booking prevention)
            int bookingId = bookingDAO.createBooking(routeId, selectedSeat.getSeatId(), passengerName);

            if (bookingId == -1) {
                System.out.println("\n❌ BOOKING FAILED! Seat " + seatNumber + " was already booked by another user.");
                System.out.println("   (Double booking prevented successfully)");
            } else {
                System.out.println("\n✅ BOOKING CONFIRMED!");
                System.out.println("   Booking ID: " + bookingId);
                System.out.println("   Please save your Booking ID for future reference.");
            }

        } catch (SQLException e) {
            System.out.println("❌ Error during booking: " + e.getMessage());
        }
    }

    /**
     * MODULE 4: Cancel a Booking
     * Cancels an existing booking and releases the seat.
     */
    private static void cancelBooking() {
        System.out.println("\n══════════════════════════════════════════");
        System.out.println("          CANCEL A BOOKING");
        System.out.println("══════════════════════════════════════════");

        try {
            int bookingId = getIntInput("Enter Booking ID to cancel: ");

            // Show booking details first
            Booking booking = bookingDAO.getBookingById(bookingId);
            if (booking == null) {
                System.out.println("❌ Booking #" + bookingId + " not found.");
                return;
            }

            if ("CANCELLED".equals(booking.getStatus())) {
                System.out.println("❌ Booking #" + bookingId + " is already cancelled.");
                return;
            }

            // Show details
            Route route = routeDAO.getRouteById(booking.getRouteId());
            System.out.println("\n── Booking Details ──────────────────────");
            System.out.printf("  Booking ID : %d%n", booking.getBookingId());
            System.out.printf("  Passenger  : %s%n", booking.getPassengerName());
            if (route != null) {
                System.out.printf("  Route      : %s → %s%n", route.getSource(), route.getDestination());
            }
            System.out.printf("  Seat ID    : %d%n", booking.getSeatId());
            System.out.printf("  Status     : %s%n", booking.getStatus());
            System.out.printf("  Booked On  : %s%n", booking.getBookingDate());
            System.out.println("─────────────────────────────────────────");

            System.out.print("Are you sure you want to cancel? (Y/N): ");
            String confirm = scanner.nextLine().trim().toUpperCase();

            if (!"Y".equals(confirm)) {
                System.out.println("  Cancellation aborted.");
                return;
            }

            boolean cancelled = bookingDAO.cancelBooking(bookingId);

            if (cancelled) {
                System.out.println("\n✅ BOOKING CANCELLED SUCCESSFULLY!");
                System.out.println("   Booking #" + bookingId + " has been cancelled.");
                System.out.println("   Seat has been released and is now available.");
            } else {
                System.out.println("❌ Unable to cancel booking. It may have already been cancelled.");
            }

        } catch (SQLException e) {
            System.out.println("❌ Error during cancellation: " + e.getMessage());
        }
    }

    /**
     * MODULE 5: View Booking Details
     * Displays details of a specific booking by ID.
     */
    private static void viewBookingDetails() {
        System.out.println("\n══════════════════════════════════════════");
        System.out.println("          BOOKING DETAILS");
        System.out.println("══════════════════════════════════════════");

        try {
            int bookingId = getIntInput("Enter Booking ID: ");

            Booking booking = bookingDAO.getBookingById(bookingId);
            if (booking == null) {
                System.out.println("❌ Booking #" + bookingId + " not found.");
                return;
            }

            Route route = routeDAO.getRouteById(booking.getRouteId());

            System.out.println("\n── Booking Information ──────────────────");
            System.out.printf("  Booking ID  : %d%n", booking.getBookingId());
            System.out.printf("  Passenger   : %s%n", booking.getPassengerName());
            if (route != null) {
                System.out.printf("  Route       : %s → %s%n", route.getSource(), route.getDestination());
                System.out.printf("  Bus         : %s%n", route.getBusName());
                System.out.printf("  Fare        : Rs.%.2f%n", route.getFare());
            }
            System.out.printf("  Seat ID     : %d%n", booking.getSeatId());
            System.out.printf("  Booked On   : %s%n", booking.getBookingDate());
            System.out.printf("  Status      : %s%n", booking.getStatus());
            System.out.println("═════════════════════════════════════════");

        } catch (SQLException e) {
            System.out.println("❌ Error fetching booking: " + e.getMessage());
        }
    }

    /**
     * MODULE 6: View All Active Bookings
     * Displays all confirmed bookings in the system.
     */
    private static void viewAllBookings() {
        System.out.println("\n══════════════════════════════════════════════════════════════════════════════");
        System.out.println("                         ALL ACTIVE BOOKINGS");
        System.out.println("══════════════════════════════════════════════════════════════════════════════");

        try {
            List<Booking> bookings = bookingDAO.getAllActiveBookings();

            if (bookings.isEmpty()) {
                System.out.println("  No active bookings found.");
                return;
            }

            System.out.printf("| %-10s | %-20s | %-10s | %-10s | %-20s | %-10s |%n",
                    "Booking ID", "Passenger", "Route ID", "Seat ID", "Booking Date", "Status");
            System.out.println("──────────────────────────────────────────────────────────────────────────────");

            for (Booking booking : bookings) {
                System.out.printf("| %-10d | %-20s | %-10d | %-10d | %-20s | %-10s |%n",
                        booking.getBookingId(),
                        booking.getPassengerName(),
                        booking.getRouteId(),
                        booking.getSeatId(),
                        booking.getBookingDate(),
                        booking.getStatus());
            }
            System.out.println("══════════════════════════════════════════════════════════════════════════════");
            System.out.println("  Total active bookings: " + bookings.size());

        } catch (SQLException e) {
            System.out.println("❌ Error fetching bookings: " + e.getMessage());
        }
    }

    /**
     * Utility: Reads an integer input from the user with validation.
     */
    private static int getIntInput(String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                String line = scanner.nextLine().trim();
                return Integer.parseInt(line);
            } catch (NumberFormatException e) {
                System.out.println("❌ Please enter a valid number.");
            }
        }
    }
}
