import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Scanner;

public class FlightBooking {

    // Database credentials - Update these according to your local setup
    static final String DB_URL = "jdbc:mysql://localhost:3306/airlinedb";
    static final String USER = "root";
    static final String PASS = "jag1917jeet";

    public static void main(String[] args) {
        Connection conn = null;
        Scanner scanner = new Scanner(System.in);

        try {
            // Accept input from the user
            System.out.print("Enter Flight ID: ");
            int flightId = scanner.nextInt();
            scanner.nextLine(); // Consume newline

            System.out.print("Enter Passenger Name: ");
            String passengerName = scanner.nextLine();

            System.out.print("Enter Seats Requested: ");
            int seatsRequested = scanner.nextInt();

            // Establish database connection
            conn = DriverManager.getConnection(DB_URL, USER, PASS);

            // Start transaction
            conn.setAutoCommit(false);

            // Check available seats in the flights table
            String checkSeatsQuery = "SELECT available_seats, price_per_seat FROM flights WHERE flight_id = ?";
            try (PreparedStatement checkStmt = conn.prepareStatement(checkSeatsQuery)) {
                checkStmt.setInt(1, flightId);
                try (ResultSet rs = checkStmt.executeQuery()) {
                    if (rs.next()) {
                        int availableSeats = rs.getInt("available_seats");
                        double pricePerSeat = rs.getDouble("price_per_seat");

                        if (availableSeats >= seatsRequested) {
                            // Deduct seats_requested from available_seats
                            String updateSeatsQuery = "UPDATE flights SET available_seats = available_seats - ? WHERE flight_id = ?";
                            try (PreparedStatement updateStmt = conn.prepareStatement(updateSeatsQuery)) {
                                updateStmt.setInt(1, seatsRequested);
                                updateStmt.setInt(2, flightId);
                                updateStmt.executeUpdate();
                            }

                            // Insert a record into bookings
                            double totalAmount = seatsRequested * pricePerSeat;
                            String insertBookingQuery = "INSERT INTO bookings (passenger_name, flight_id, seats_booked, total_amount) VALUES (?, ?, ?, ?)";
                            try (PreparedStatement insertStmt = conn.prepareStatement(insertBookingQuery)) {
                                insertStmt.setString(1, passengerName);
                                insertStmt.setInt(2, flightId);
                                insertStmt.setInt(3, seatsRequested);
                                insertStmt.setDouble(4, totalAmount);
                                insertStmt.executeUpdate();
                            }

                            // If successful -> commit and print
                            conn.commit();
                            System.out.println("Booking Successful!");

                        } else {
                            // If seats are insufficient -> rollback and print
                            conn.rollback();
                            System.out.println("Booking Failed: Not enough seats available");
                        }
                    } else {
                        // Flight not found
                        conn.rollback();
                        System.out.println("Booking Failed: Flight not found");
                    }
                }
            }

        } catch (SQLException e) {
            // If any error occurs, rollback the transaction
            if (conn != null) {
                try {
                    conn.rollback();
                    System.out.println("Transaction rolled back due to database error.");
                } catch (SQLException ex) {
                    ex.printStackTrace();
                }
            }
            e.printStackTrace();
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            // Clean up resources
            scanner.close();
            if (conn != null) {
                try {
                    conn.setAutoCommit(true); // Reset to default behavior
                    conn.close();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
            }
        }
    }
}
