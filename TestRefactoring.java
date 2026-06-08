import dao.UserDAO;
import dao.RideDAO;
import dao.ComplaintDAO;
import model.User;
import model.Ride;
import model.Complaint;
import config.DBConnection;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

public class TestRefactoring {
    public static void main(String[] args) {
        System.out.println("=== STARTING SPECIALIZATION & TIMESTAMP REFINE TESTS ===");
        UserDAO userDAO = new UserDAO();
        RideDAO rideDAO = new RideDAO();
        ComplaintDAO complaintDAO = new ComplaintDAO();

        try {
            // 1. Clear database tables first to have a clean slate
            try (Connection conn = DBConnection.getConnection(); Statement stmt = conn.createStatement()) {
                stmt.executeUpdate("DELETE FROM complaints");
                stmt.executeUpdate("DELETE FROM bookings");
                stmt.executeUpdate("DELETE FROM drivers");
                stmt.executeUpdate("DELETE FROM users WHERE role != 'ADMIN'");
            }
            System.out.println("[1] Database cleared successfully.");

            // 2. Create a customer and a driver
            User customer = new User("John Doe", "john@gmail.com", "password123!", "USER", "9999999999");
            User driver = new User("Jane Driver", "jane@gmail.com", "driverpass123!", "DRIVER", "8888888888", "DL-9999");

            userDAO.saveUser(customer);
            userDAO.saveUser(driver);
            System.out.println("[2] Customer and Driver saved.");

            // Load them back to populate their integer IDs and test LEFT JOIN drivers specialization
            customer = userDAO.findUser("john@gmail.com");
            driver = userDAO.findUser("jane@gmail.com");

            System.out.println("Loaded Customer ID: " + customer.getId() + ", License No: " + customer.getLicenseNo() + " (Expected: null)");
            System.out.println("Loaded Driver ID: " + driver.getId() + ", License No: " + driver.getLicenseNo() + " (Expected: DL-9999)");

            if (customer.getLicenseNo() != null) {
                throw new Exception("Error: Customer should have null license number in database.");
            }
            if (!"DL-9999".equals(driver.getLicenseNo())) {
                throw new Exception("Error: Driver license number was not loaded properly.");
            }

            // Verify the drivers table has exactly one row and users table has two rows (Specialization check)
            try (Connection conn = DBConnection.getConnection(); Statement stmt = conn.createStatement()) {
                try (ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM drivers")) {
                    if (rs.next() && rs.getInt(1) != 1) {
                        throw new Exception("Error: drivers specialization table should have exactly 1 row.");
                    }
                }
                try (ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM users WHERE role != 'ADMIN'")) {
                    if (rs.next() && rs.getInt(1) != 2) {
                        throw new Exception("Error: users table should have exactly 2 rows.");
                    }
                }
            }
            System.out.println("[2.1] 1-to-1 Specialized Subtyping Table Verified (Zero Redundant Nulls in users table!).");

            // 3. Book a ride using the customer's integer ID
            Ride ride = new Ride(customer.getId(), "Location A", "Location B", "Route A->B", 5.2, 150.0, "CAB", 2);
            rideDAO.bookRide(ride);
            System.out.println("[3] Ride booked successfully.");

            // Fetch the booked ride ID and test auto-populating timestamps
            int bookingId = -1;
            java.sql.Timestamp bookingTimestamp = null;
            try (Connection conn = DBConnection.getConnection(); Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT id, timestamp FROM bookings WHERE user_id = " + customer.getId())) {
                if (rs.next()) {
                    bookingId = rs.getInt("id");
                    bookingTimestamp = rs.getTimestamp("timestamp");
                }
            }
            System.out.println("Booked Ride ID: " + bookingId + ", Native Timestamp: " + bookingTimestamp);
            if (bookingId <= 0) {
                throw new Exception("Error: Booking was not found in database.");
            }
            if (bookingTimestamp == null) {
                throw new Exception("Error: Native database timestamp was not auto-generated.");
            }

            // 4. Accept the ride using the driver
            rideDAO.updateRideStatus(bookingId, "ACCEPTED", "jane@gmail.com");
            System.out.println("[4] Driver accepted the ride.");

            // Check if driver_id was correctly saved as an integer in the DB
            int dbDriverId = -1;
            try (Connection conn = DBConnection.getConnection(); Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT driver_id FROM bookings WHERE id = " + bookingId)) {
                if (rs.next()) {
                    dbDriverId = rs.getInt("driver_id");
                }
            }
            System.out.println("DB Driver ID in Bookings: " + dbDriverId);
            if (dbDriverId != driver.getId()) {
                throw new Exception("Error: Driver ID in bookings does not match driver.getId()");
            }

            // 5. File a complaint using the customer's integer ID
            Complaint complaint = new Complaint(customer.getId(), "Driver took a long route.");
            complaintDAO.saveComplaint(complaint);
            System.out.println("[5] Complaint filed successfully.");

            // Fetch the complaint ID and timestamp
            int complaintId = -1;
            java.sql.Timestamp complaintTimestamp = null;
            try (Connection conn = DBConnection.getConnection(); Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT id, timestamp FROM complaints WHERE user_id = " + customer.getId())) {
                if (rs.next()) {
                    complaintId = rs.getInt("id");
                    complaintTimestamp = rs.getTimestamp("timestamp");
                }
            }
            System.out.println("Filed Complaint ID: " + complaintId + ", Native Timestamp: " + complaintTimestamp);
            if (complaintTimestamp == null) {
                throw new Exception("Error: Complaint native timestamp was not auto-generated.");
            }

            // 6. Test cascading delete (Delete the Customer)
            System.out.println("[6] Deleting customer: " + customer.getEmail());
            userDAO.deleteUser(customer.getEmail());

            // Check if bookings and complaints associated with the customer were cascaded
            int bookingsCount = -1;
            try (Connection conn = DBConnection.getConnection(); Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM bookings WHERE user_id = " + customer.getId())) {
                if (rs.next()) {
                    bookingsCount = rs.getInt(1);
                }
            }
            System.out.println("Bookings remaining for customer: " + bookingsCount);

            int complaintsCount = -1;
            try (Connection conn = DBConnection.getConnection(); Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM complaints WHERE user_id = " + customer.getId())) {
                if (rs.next()) {
                    complaintsCount = rs.getInt(1);
                }
            }
            System.out.println("Complaints remaining for customer: " + complaintsCount);

            if (bookingsCount == 0 && complaintsCount == 0) {
                System.out.println(">>> SUCCESS: ON DELETE CASCADE worked flawlessly! <<<");
            } else {
                throw new Exception("Error: Cascading delete failed.");
            }

        } catch (Exception e) {
            System.err.println(">>> TEST FAILED: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
