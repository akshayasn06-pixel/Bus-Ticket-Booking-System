# BUS TICKET BOOKING SYSTEM

## 1. Introduction

The **Bus Ticket Booking System** is a Java-based console application designed to automate and streamline the process of reserving bus tickets. Built using **Core Java** and **JDBC (Java Database Connectivity)** with a **MySQL** relational database, the system provides a complete solution for managing bus routes, seat allocation, ticket booking, and cancellation.

In the traditional manual system, passengers had to physically visit bus counters, wait in long queues, and rely on paper-based records to book tickets. This often led to errors such as double booking of the same seat, mismanagement of seat availability, and time-consuming manual record-keeping. The Bus Ticket Booking System eliminates these inefficiencies by providing a computerized, database-driven solution where seat availability is tracked in real-time, bookings are processed through **JDBC transactions**, and double booking is prevented at the SQL level using **atomic conditional updates**.

The system follows a modular, layered architecture separating concerns into **Model**, **Data Access Object (DAO)**, and **Application** layers, promoting code reusability, maintainability, and scalability.

---

## 2. Problem Statement

Manual bus ticket booking systems suffer from several critical issues:

1. **Double Booking**: Without a centralized system, the same seat can be accidentally sold to multiple passengers, leading to conflicts and customer dissatisfaction.

2. **No Real-Time Availability**: Counter staff must manually check paper charts or spreadsheets to determine which seats are available, causing delays and human errors.

3. **Inefficient Cancellation**: Cancelling a ticket and making the seat available again requires manual updating of multiple records, which is error-prone and time-consuming.

4. **Lack of Record Keeping**: Paper-based systems make it difficult to track booking history, generate reports, or retrieve passenger information quickly.

5. **Scalability Issues**: As the number of routes and passengers increases, manual systems become increasingly difficult to manage and maintain.

**The Bus Ticket Booking System addresses all these problems** by implementing a database-driven solution where:
- Seat availability is tracked in real-time through the `seats` table
- Double booking is **prevented at the database level** using atomic SQL updates (`UPDATE seats SET is_booked = TRUE WHERE seat_id = ? AND is_booked = FALSE`)
- Booking and cancellation are performed as **JDBC transactions**, ensuring data consistency across the `bookings` and `seats` tables
- All records are persistently stored in MySQL for easy retrieval and reporting

---

## 3. Objectives of the Project

### Primary Objectives

1. **Automate Ticket Booking**: Provide a menu-driven console interface for passengers to view routes, check seat availability, and book tickets efficiently.

2. **Prevent Double Booking**: Implement SQL-level seat locking using atomic conditional UPDATE queries to ensure no two passengers can book the same seat.

3. **Enable Ticket Cancellation**: Allow passengers to cancel bookings by Booking ID, automatically releasing the seat for future passengers.

4. **Real-Time Seat Availability**: Display an accurate seat map showing which seats are available and which are booked for any given route.

5. **Maintain Booking Records**: Store all booking and cancellation records in a relational database for audit trails and future reference.

### Secondary Objectives

6. **Demonstrate JDBC Operations**: Showcase practical use of JDBC `PreparedStatement`, `Statement`, `ResultSet`, transactions (`setAutoCommit`, `commit`, `rollback`), and connection management.

7. **Follow Layered Architecture**: Separate the application into Model, DAO, and Application layers for clean code organization and maintainability.

8. **Ensure Data Integrity**: Use SQL foreign keys, unique constraints, and transactional operations to maintain referential integrity across tables.

---

## 4. Scope of the Project

### In Scope

| Feature | Description |
|---------|-------------|
| **Route Management** | View all available bus routes with source, destination, fare, and bus name |
| **Seat Availability** | Visual seat map display (40 seats per bus) showing available/booked status |
| **Ticket Booking** | Book a seat by selecting route, seat number, and entering passenger name |
| **Double Booking Prevention** | Atomic SQL update ensures same seat cannot be booked twice |
| **Ticket Cancellation** | Cancel by Booking ID; seat automatically released back to available |
| **Booking History** | View individual booking details or all active bookings |
| **Database Persistence** | All data stored in MySQL using JDBC with transaction support |

### Out of Scope (Future Enhancements)

| Feature | Reason |
|---------|--------|
| User Authentication / Login | Not required for current project scope |
| Online Payment Integration | Requires third-party payment gateway |
| Web-based UI | Current scope is console-based; can be extended to JSP/Servlet |
| Multi-city / Transfer Routes | Single source-destination routes only |
| Dynamic Pricing | Fixed fare per route |
| Email/SMS Notifications | Requires external API integration |

---

## 5. System Architecture

### 5.1 Architecture Overview

The system follows a **3-Layer Architecture** pattern:

```
┌─────────────────────────────────────────────────────────┐
│                  PRESENTATION LAYER                      │
│              (BusTicketBookingApp.java)                   │
│         Console Menu → User Input/Output                 │
└──────────────────────┬──────────────────────────────────┘
                       │ calls
┌──────────────────────▼──────────────────────────────────┐
│                DATA ACCESS LAYER (DAO)                    │
│  ┌──────────────┐ ┌──────────────┐ ┌──────────────────┐ │
│  │  RouteDAO     │ │  SeatDAO     │ │  BookingDAO      │ │
│  │  - getAllRoutes│ │ -getAvailable│ │ -createBooking   │ │
│  │  - getById    │ │ -bookSeat    │ │ -cancelBooking   │ │
│  │              │ │ -releaseSeat │ │ -getBookingById  │ │
│  └──────────────┘ └──────────────┘ └──────────────────┘ │
└──────────────────────┬──────────────────────────────────┘
                       │ JDBC calls
┌──────────────────────▼──────────────────────────────────┐
│                  DATABASE LAYER                          │
│              (MySQL - bus_booking_system)                 │
│  ┌──────────┐  ┌──────────┐  ┌──────────────┐          │
│  │  routes   │  │  seats   │  │  bookings    │          │
│  └──────────┘  └──────────┘  └──────────────┘          │
└─────────────────────────────────────────────────────────┘
```

### 5.2 Module Descriptions

| Module | File | Layer | Responsibility |
|--------|------|-------|----------------|
| **DB Connection** | `db/DBConnection.java` | Utility | Singleton JDBC connection to MySQL using `DriverManager` |
| **Route Model** | `model/Route.java` | Model | POJO with routeId, source, destination, distanceKm, fare, busName |
| **Seat Model** | `model/Seat.java` | Model | POJO with seatId, routeId, seatNumber, isBooked |
| **Booking Model** | `model/Booking.java` | Model | POJO with bookingId, routeId, seatId, passengerName, bookingDate, status |
| **Route DAO** | `dao/RouteDAO.java` | DAO | SELECT queries for routes using `Statement` and `PreparedStatement` |
| **Seat DAO** | `dao/SeatDAO.java` | DAO | Seat availability, booking (with double-booking prevention), releasing |
| **Booking DAO** | `dao/BookingDAO.java` | DAO | Transactional booking creation and cancellation using `commit`/`rollback` |
| **Main App** | `app/BusTicketBookingApp.java` | Presentation | 7-option menu: view routes, availability, book, cancel, details, all bookings, exit |

### 5.3 Seat Allocation Flowchart

```
User selects "Book a Ticket"
        │
        ▼
Display available routes
        │
        ▼
User selects Route ID
        │
        ▼
  ┌─ Route exists? ──┐
  │ No               │ Yes
  ▼                  ▼
Show error     Fetch available seats
                     │
                     ▼
              ┌─ Seats available? ──┐
              │ No                  │ Yes
              ▼                    ▼
         Show error          Display seat map
                                   │
                                   ▼
                          User selects Seat Number
                                   │
                                   ▼
                         ┌─ Seat valid & free? ──┐
                         │ No                    │ Yes
                         ▼                      ▼
                    Show error          User enters Passenger Name
                                              │
                                              ▼
                                    Show Booking Summary
                                              │
                                              ▼
                                     ┌─ Confirm? (Y/N) ─┐
                                     │ No                │ Yes
                                     ▼                  ▼
                                  Abort         BEGIN TRANSACTION
                                                       │
                                                       ▼
                                          UPDATE seats SET is_booked=TRUE
                                          WHERE seat_id=? AND is_booked=FALSE
                                                       │
                                                       ▼
                                              ┌─ Rows updated > 0? ─┐
                                              │ No                   │ Yes
                                              ▼                     ▼
                                          ROLLBACK            INSERT booking
                                     (Double booking              │
                                      prevented!)                 ▼
                                                            COMMIT
                                                               │
                                                               ▼
                                                    "Booking Confirmed!"
                                                    Show Booking ID
```

### 5.4 Technology Stack

| Component | Technology |
|-----------|-----------|
| Programming Language | Java (JDK 8+) |
| Database | MySQL Server 8.0 |
| JDBC Driver | MySQL Connector/J 9.5.0 |
| IDE | Any (VS Code, IntelliJ, Eclipse) |
| Build | Manual `javac` compilation |

---

## 6. Database Design

### 6.1 Entity-Relationship Diagram

```
┌──────────────┐       ┌──────────────┐       ┌──────────────────┐
│   ROUTES     │       │    SEATS     │       │    BOOKINGS      │
├──────────────┤       ├──────────────┤       ├──────────────────┤
│ *route_id PK │──┐    │ *seat_id  PK │──┐    │ *booking_id  PK  │
│  source      │  │    │  route_id FK │  │    │  route_id    FK  │
│  destination │  └───>│  seat_number │  └───>│  seat_id     FK  │
│  distance_km │       │  is_booked   │       │  passenger_name  │
│  fare        │       └──────────────┘       │  booking_date    │
│  bus_name    │         UNIQUE(route_id,      │  status          │
└──────────────┘         seat_number)          └──────────────────┘
      1 : N                                          N : 1
```

**Relationships:**
- One **Route** has many **Seats** (1:N) — 40 seats per route
- One **Seat** can have many **Bookings** over time (1:N) — but only one CONFIRMED at a time
- One **Route** can have many **Bookings** (1:N)

### 6.2 Table Definitions

#### Routes Table
```sql
CREATE TABLE routes (
    route_id    INT PRIMARY KEY AUTO_INCREMENT,
    source      VARCHAR(100) NOT NULL,
    destination VARCHAR(100) NOT NULL,
    distance_km DECIMAL(6,2),
    fare        DECIMAL(8,2) NOT NULL,
    bus_name    VARCHAR(100) NOT NULL
);
```

#### Seats Table
```sql
CREATE TABLE seats (
    seat_id     INT PRIMARY KEY AUTO_INCREMENT,
    route_id    INT NOT NULL,
    seat_number INT NOT NULL,
    is_booked   BOOLEAN DEFAULT FALSE,
    FOREIGN KEY (route_id) REFERENCES routes(route_id) ON DELETE CASCADE,
    UNIQUE(route_id, seat_number)
);
```

#### Bookings Table
```sql
CREATE TABLE bookings (
    booking_id     INT PRIMARY KEY AUTO_INCREMENT,
    route_id       INT NOT NULL,
    seat_id        INT NOT NULL,
    passenger_name VARCHAR(150) NOT NULL,
    booking_date   TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    status         VARCHAR(20) DEFAULT 'CONFIRMED',
    FOREIGN KEY (route_id) REFERENCES routes(route_id),
    FOREIGN KEY (seat_id)  REFERENCES seats(seat_id)
);
```

### 6.3 Sample Data

#### Routes
| route_id | source | destination | distance_km | fare | bus_name |
|----------|--------|-------------|-------------|------|----------|
| 1 | Chennai | Bangalore | 350.00 | 750.00 | Express Deluxe A1 |
| 2 | Mumbai | Pune | 150.00 | 400.00 | Shivneri Gold |
| 3 | Delhi | Jaipur | 280.00 | 600.00 | Royal Rajasthan |
| 4 | Hyderabad | Vijayawada | 275.00 | 550.00 | AP Express |
| 5 | Kolkata | Siliguri | 560.00 | 900.00 | North Bengal Express |

- Total seats: **200** (40 seats × 5 routes)

### 6.4 Key SQL Queries Used

| Operation | SQL Query | JDBC Class Used |
|-----------|-----------|-----------------|
| Get all routes | `SELECT * FROM routes ORDER BY route_id` | `Statement` |
| Get route by ID | `SELECT * FROM routes WHERE route_id = ?` | `PreparedStatement` |
| Get available seats | `SELECT * FROM seats WHERE route_id = ? AND is_booked = FALSE` | `PreparedStatement` |
| **Book seat (prevents double booking)** | `UPDATE seats SET is_booked = TRUE WHERE seat_id = ? AND is_booked = FALSE` | `PreparedStatement` |
| Create booking | `INSERT INTO bookings (route_id, seat_id, passenger_name, status) VALUES (?, ?, ?, 'CONFIRMED')` | `PreparedStatement` |
| Cancel booking | `UPDATE bookings SET status = 'CANCELLED' WHERE booking_id = ? AND status = 'CONFIRMED'` | `PreparedStatement` |
| Release seat | `UPDATE seats SET is_booked = FALSE WHERE seat_id = ?` | `PreparedStatement` |

### 6.5 Double Booking Prevention Mechanism

The critical query that prevents double booking:

```sql
UPDATE seats SET is_booked = TRUE WHERE seat_id = ? AND is_booked = FALSE;
```

- If **`affected rows = 1`** → Seat was free and is now booked ✅
- If **`affected rows = 0`** → Seat was already booked by someone else, **transaction rolls back** ❌

This is wrapped in a **JDBC transaction** (`conn.setAutoCommit(false)`, `conn.commit()`, `conn.rollback()`) to ensure both the `seats` and `bookings` tables remain consistent.

---

## 7. Conclusion

The Bus Ticket Booking System successfully demonstrates a practical application of **Java**, **JDBC**, and **MySQL** for managing real-world bus ticket operations. The system ensures data integrity through SQL transactions, prevents double booking through atomic conditional updates, and provides a user-friendly console interface for all booking operations.
