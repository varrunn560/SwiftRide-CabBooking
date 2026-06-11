package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import model.Ride;

public class RideDAO extends BaseDAO {
    public void bookRide(Ride ride) throws SQLException {
        String sql = "INSERT INTO bookings(user_id, source, destination, route, distance, fare, ride_type, passengers, timestamp, status, scheduled_time) "
            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (
            Connection conn = getConnection();
            PreparedStatement ps = conn.prepareStatement(sql)
        ) {
            ps.setInt(1, ride.getUserId());
            ps.setString(2, ride.getSource());
            ps.setString(3, ride.getDestination());
            ps.setString(4, ride.getRoute());
            ps.setDouble(5, ride.getDistance());
            ps.setDouble(6, ride.getFare());
            ps.setString(7, ride.getRideType());
            ps.setInt(8, ride.getPassengers());
            ps.setLong(9, System.currentTimeMillis());
            
            if (ride.getScheduledTime() != null) {
                ps.setString(10, "SCHEDULED");
                ps.setLong(11, ride.getScheduledTime());
            } else {
                ps.setString(10, "PENDING");
                ps.setNull(11, java.sql.Types.BIGINT);
            }
            
            ps.executeUpdate();
        }
    }

    public void showUserRides(String email) throws SQLException {
        String sql = "SELECT b.*, u.email AS user_email, d.email AS driver_email "
            + "FROM bookings b "
            + "JOIN users u ON b.user_id = u.id "
            + "LEFT JOIN users d ON b.driver_id = d.id "
            + "WHERE u.email = ? "
            + "ORDER BY b.timestamp DESC";

        try (
            Connection conn = getConnection();
            PreparedStatement ps = conn.prepareStatement(sql)
        ) {
            ps.setString(1, email);

            try (ResultSet rs = ps.executeQuery()) {
                printRides(rs);
            }
        }
    }

    public void showAllRides() throws SQLException {
        String sql = "SELECT b.*, u.email AS user_email, d.email AS driver_email "
            + "FROM bookings b "
            + "JOIN users u ON b.user_id = u.id "
            + "LEFT JOIN users d ON b.driver_id = d.id "
            + "ORDER BY b.timestamp DESC";

        try (
            Connection conn = getConnection();
            PreparedStatement ps = conn.prepareStatement(sql);
            ResultSet rs = ps.executeQuery()
        ) {
            printRides(rs);
        }
    }

    public void showPendingRides() throws SQLException {
        String sql = "SELECT b.*, u.email AS user_email, d.email AS driver_email "
            + "FROM bookings b "
            + "JOIN users u ON b.user_id = u.id "
            + "LEFT JOIN users d ON b.driver_id = d.id "
            + "WHERE b.status = 'PENDING' "
            + "ORDER BY b.timestamp DESC";

        try (
            Connection conn = getConnection();
            PreparedStatement ps = conn.prepareStatement(sql);
            ResultSet rs = ps.executeQuery()
        ) {
            printRides(rs);
        }
    }

    public void updateRideStatus(int bookingId, String status, String driverEmail) throws SQLException {
        int driverId = 0;
        try {
            driverId = new UserDAO().getUserIdByEmail(driverEmail);
        } catch (Exception e) {
            throw new SQLException("Driver user not found: " + e.getMessage());
        }

        if ("ACCEPTED".equalsIgnoreCase(status)) {
            String checkSql = "SELECT COUNT(*) FROM bookings WHERE driver_id = ? AND status IN ('ACCEPTED', 'STARTED') FOR UPDATE";
            String checkBookingSql = "SELECT status FROM bookings WHERE id = ? FOR UPDATE";
            String updateSql = "UPDATE bookings SET status = 'ACCEPTED', driver_id = ? WHERE id = ?";

            Connection conn = null;
            try {
                conn = getConnection();
                conn.setAutoCommit(false);

                // 1. Lock and check if driver is busy
                try (PreparedStatement psCheck = conn.prepareStatement(checkSql)) {
                    psCheck.setInt(1, driverId);
                    try (ResultSet rs = psCheck.executeQuery()) {
                        if (rs.next() && rs.getInt(1) > 0) {
                            throw new SQLException("You are already busy with another active ride! Complete your current ride first.");
                        }
                    }
                }

                // 2. Lock and check if the booking itself is still PENDING
                try (PreparedStatement psCheckBooking = conn.prepareStatement(checkBookingSql)) {
                    psCheckBooking.setInt(1, bookingId);
                    try (ResultSet rs = psCheckBooking.executeQuery()) {
                        if (rs.next()) {
                            String currentStatus = rs.getString("status");
                            if (!"PENDING".equalsIgnoreCase(currentStatus)) {
                                throw new SQLException("This ride is no longer pending (already accepted or cancelled).");
                            }
                        } else {
                            throw new SQLException("Booking not found: " + bookingId);
                        }
                    }
                }

                // 3. Update the booking status
                try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
                    ps.setInt(1, driverId);
                    ps.setInt(2, bookingId);
                    ps.executeUpdate();
                }

                conn.commit();
            } catch (SQLException e) {
                if (conn != null) {
                    try { conn.rollback(); } catch (SQLException ex) {}
                }
                throw e;
            } finally {
                if (conn != null) {
                    try { conn.close(); } catch (SQLException ex) {}
                }
            }

        } else if ("COMPLETED".equalsIgnoreCase(status)) {
            String getBookingSql = "SELECT user_id, driver_id, fare, status FROM bookings WHERE id = ? FOR UPDATE";
            String updateBookingSql = "UPDATE bookings SET status = 'COMPLETED' WHERE id = ?";
            
            Connection conn = null;
            try {
                conn = getConnection();
                conn.setAutoCommit(false);
                
                int passengerId = 0;
                int actualDriverId = 0;
                double fare = 0;
                String currentStatus = "";
                
                try (PreparedStatement psGet = conn.prepareStatement(getBookingSql)) {
                    psGet.setInt(1, bookingId);
                    try (ResultSet rs = psGet.executeQuery()) {
                        if (rs.next()) {
                            passengerId = rs.getInt("user_id");
                            actualDriverId = rs.getInt("driver_id");
                            fare = rs.getDouble("fare");
                            currentStatus = rs.getString("status");
                        }
                    }
                }
                
                if (passengerId == 0) {
                    throw new SQLException("Booking not found: " + bookingId);
                }
                
                if ("COMPLETED".equalsIgnoreCase(currentStatus)) {
                    throw new SQLException("Ride is already completed!");
                }
                
                if (actualDriverId != driverId) {
                    throw new SQLException("Unauthorized: You are not the driver assigned to this ride.");
                }
                
                // Deduct from passenger, credit to driver
                UserDAO userDAO = new UserDAO();
                userDAO.deductBalance(passengerId, fare, conn);
                userDAO.addBalance(driverId, fare, conn);
                
                // Log transactions in ledger
                userDAO.logTransaction(passengerId, fare, "DEBIT", bookingId, conn);
                userDAO.logTransaction(driverId, fare, "CREDIT", bookingId, conn);
                
                // Update booking status
                try (PreparedStatement psUpdate = conn.prepareStatement(updateBookingSql)) {
                    psUpdate.setInt(1, bookingId);
                    psUpdate.executeUpdate();
                }
                
                conn.commit();
            } catch (SQLException e) {
                if (conn != null) {
                    try {
                        conn.rollback();
                    } catch (SQLException ex) {
                        // ignore
                    }
                }
                throw e;
            } finally {
                if (conn != null) {
                    try {
                        conn.close();
                    } catch (SQLException e) {
                        // ignore
                    }
                }
            }
        } else {
            // Standard status update (STARTED, CANCELLED)
            String sql = "UPDATE bookings SET status = ?, driver_id = ? WHERE id = ?";
            try (
                Connection conn = getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)
            ) {
                ps.setString(1, status);
                ps.setInt(2, driverId);
                ps.setInt(3, bookingId);
                ps.executeUpdate();
            }
        }
    }

    public ResultSet getHistoricalBookings(int userId, Connection conn) throws SQLException {
        String sql = "SELECT b.*, d.email AS driver_email "
            + "FROM bookings b "
            + "LEFT JOIN users d ON b.driver_id = d.id "
            + "WHERE b.user_id = ? "
            + "ORDER BY b.timestamp DESC";
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setInt(1, userId);
        return ps.executeQuery();
    }

    public ResultSet getPendingBookings(Connection conn) throws SQLException {
        String sql = "SELECT b.*, u.email AS user_email "
            + "FROM bookings b "
            + "JOIN users u ON b.user_id = u.id "
            + "WHERE b.status = 'PENDING' "
            + "ORDER BY b.timestamp DESC";
        PreparedStatement ps = conn.prepareStatement(sql);
        return ps.executeQuery();
    }

    public ResultSet getDriverBookings(int driverId, Connection conn) throws SQLException {
        String sql = "SELECT b.*, u.email AS user_email "
            + "FROM bookings b "
            + "JOIN users u ON b.user_id = u.id "
            + "WHERE b.driver_id = ? "
            + "ORDER BY b.timestamp DESC";
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setInt(1, driverId);
        return ps.executeQuery();
    }

    private void printRides(ResultSet rs) throws SQLException {
        boolean empty = true;

        while (rs.next()) {
            if (hasColumn(rs, "id")) {
                System.out.println("Booking Id: " + rs.getInt("id"));
            }
            System.out.println("User: " + rs.getString("user_email"));
            System.out.println("Type: " + rs.getString("ride_type") + " (" + rs.getInt("passengers") + " passenger(s))");
            System.out.println("From: " + rs.getString("source") + " to " + rs.getString("destination"));
            System.out.println("Route: " + rs.getString("route"));
            System.out.println("Distance: " + rs.getDouble("distance") + " km");
            System.out.println("Fare: Rs " + rs.getDouble("fare"));
            if (hasColumn(rs, "status")) {
                System.out.println("Status: " + rs.getString("status"));
            }
            if (hasColumn(rs, "driver_email")) {
                String dEmail = rs.getString("driver_email");
                System.out.println("Driver: " + (dEmail == null ? "Not Assigned" : dEmail));
            }
            if (hasColumn(rs, "timestamp")) {
                long epochMs = rs.getLong("timestamp");
                String formattedDate = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date(epochMs));
                System.out.println("Time: " + formattedDate);
            }
            System.out.println("----------------------------");
            empty = false;
        }

        if (empty) {
            System.out.println("No bookings found.");
        }
    }

    private boolean hasColumn(ResultSet rs, String columnName) throws SQLException {
        int count = rs.getMetaData().getColumnCount();

        for (int i = 1; i <= count; i++) {
            if (rs.getMetaData().getColumnLabel(i).equalsIgnoreCase(columnName) ||
                rs.getMetaData().getColumnName(i).equalsIgnoreCase(columnName)) {
                return true;
            }
        }

        return false;
    }
    public ResultSet getAllBookings(Connection conn) throws SQLException {
        String sql = "SELECT b.*, u.email AS user_email, d.email AS driver_email " +
                "FROM bookings b " +
                "JOIN users u ON b.user_id = u.id " +
                "LEFT JOIN users d ON b.driver_id = d.id " +
                "ORDER BY b.timestamp DESC";
        return conn.prepareStatement(sql).executeQuery();
    }

    public int activateDueRides(Connection conn) throws SQLException {
        String sql = "UPDATE bookings SET status = 'PENDING' WHERE status = 'SCHEDULED' AND scheduled_time <= ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, System.currentTimeMillis());
            return ps.executeUpdate();
        }
    }
}
