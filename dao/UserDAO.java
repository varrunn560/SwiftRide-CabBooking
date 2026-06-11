package dao;

import exception.UserNotFoundException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import model.User;
import util.PasswordUtil;

public class UserDAO extends BaseDAO {
    public void saveUser(User user) throws SQLException {
        String sqlUser = "INSERT INTO users(name, email, password, role, phone, created_at) VALUES (?, ?, ?, ?, ?, ?)";
        String sqlDriver = "INSERT INTO drivers(user_id, license_no) VALUES (?, ?)";

        Connection conn = null;
        try {
            conn = getConnection();
            conn.setAutoCommit(false); // Begin Transaction context

            try (PreparedStatement psUser = conn.prepareStatement(sqlUser, java.sql.Statement.RETURN_GENERATED_KEYS)) {
                psUser.setString(1, user.getName());
                psUser.setString(2, user.getEmail());
                psUser.setString(3, user.getPassword());
                psUser.setString(4, user.getRole());
                psUser.setString(5, user.getPhone());
                psUser.setLong(6, System.currentTimeMillis());
                psUser.executeUpdate();

                int generatedId = 0;
                try (ResultSet rs = psUser.getGeneratedKeys()) {
                    if (rs.next()) {
                        generatedId = rs.getInt(1);
                    }
                }

                if (generatedId == 0) {
                    throw new SQLException("Creating user failed, no ID obtained.");
                }

                // If user is a DRIVER, insert license details into drivers table in the same transaction
                if ("DRIVER".equalsIgnoreCase(user.getRole()) && user.getLicenseNo() != null) {
                    try (PreparedStatement psDriver = conn.prepareStatement(sqlDriver)) {
                        psDriver.setInt(1, generatedId);
                        psDriver.setString(2, user.getLicenseNo());
                        psDriver.executeUpdate();
                    }
                }
            }
            conn.commit(); // Commit transaction on success
        } catch (SQLException e) {
            if (conn != null) {
                try {
                    conn.rollback(); // Rollback if any part fails
                } catch (SQLException ex) {
                    // Ignore or log
                }
            }
            throw e;
        } finally {
            if (conn != null) {
                try {
                    conn.close();
                } catch (SQLException e) {
                    // Ignore
                }
            }
        }
    }

    public User findUser(String email) throws SQLException, UserNotFoundException {
        String sql = "SELECT u.*, d.license_no "
                + "FROM users u "
                + "LEFT JOIN drivers d ON u.id = d.user_id "
                + "WHERE u.email = ?";

        try (
                Connection conn = getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)
        ) {
            ps.setString(1, email);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new User(
                            rs.getInt("id"),
                            rs.getString("name"),
                            rs.getString("email"),
                            rs.getString("password"),
                            rs.getString("role"),
                            rs.getString("phone"),
                            rs.getString("license_no"),
                            rs.getDouble("balance")
                    );
                }
            }
        }

        throw new UserNotFoundException("User not found.");
    }

    public int getUserIdByEmail(String email) throws SQLException, UserNotFoundException {
        String sql = "SELECT id FROM users WHERE email = ?";
        try (
                Connection conn = getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)
        ) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("id");
                }
            }
        }
        throw new UserNotFoundException("User with email " + email + " not found.");
    }

    public User findUserById(int id) throws SQLException, UserNotFoundException {
        String sql = "SELECT u.*, d.license_no "
                + "FROM users u "
                + "LEFT JOIN drivers d ON u.id = d.user_id "
                + "WHERE u.id = ?";
        try (
                Connection conn = getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)
        ) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new User(
                            rs.getInt("id"),
                            rs.getString("name"),
                            rs.getString("email"),
                            rs.getString("password"),
                            rs.getString("role"),
                            rs.getString("phone"),
                            rs.getString("license_no"),
                            rs.getDouble("balance")
                    );
                }
            }
        }
        throw new UserNotFoundException("User not found.");
    }

    public boolean emailExists(String email) throws SQLException {
        String sql = "SELECT email FROM users WHERE email = ?";

        try (
                Connection conn = getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)
        ) {
            ps.setString(1, email);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public void updateRole(String email, String role) throws SQLException {
        String sqlUpdateRole = "UPDATE users SET role = ? WHERE email = ?";
        String sqlCheckDriver = "SELECT id FROM users WHERE email = ?";
        String sqlCheckLicense = "SELECT COUNT(*) FROM drivers WHERE user_id = ?";
        String sqlInsertLicense = "INSERT INTO drivers(user_id, license_no) VALUES (?, ?)";
        String sqlDeleteLicense = "DELETE FROM drivers WHERE user_id = ?";

        Connection conn = null;
        try {
            conn = getConnection();
            conn.setAutoCommit(false);

            int userId = 0;
            try (PreparedStatement psId = conn.prepareStatement(sqlCheckDriver)) {
                psId.setString(1, email);
                try (ResultSet rs = psId.executeQuery()) {
                    if (rs.next()) {
                        userId = rs.getInt("id");
                    }
                }
            }

            if (userId == 0) {
                throw new SQLException("User not found: " + email);
            }

            try (PreparedStatement psUpdate = conn.prepareStatement(sqlUpdateRole)) {
                psUpdate.setString(1, role);
                psUpdate.setString(2, email);
                psUpdate.executeUpdate();
            }

            if ("DRIVER".equalsIgnoreCase(role)) {
                boolean licenseExists = false;
                try (PreparedStatement psCheck = conn.prepareStatement(sqlCheckLicense)) {
                    psCheck.setInt(1, userId);
                    try (ResultSet rs = psCheck.executeQuery()) {
                        if (rs.next() && rs.getInt(1) > 0) {
                            licenseExists = true;
                        }
                    }
                }

                if (!licenseExists) {
                    try (PreparedStatement psInsert = conn.prepareStatement(sqlInsertLicense)) {
                        psInsert.setInt(1, userId);
                        psInsert.setString(2, "DL-" + String.valueOf(System.currentTimeMillis()).substring(5));
                        psInsert.executeUpdate();
                    }
                }
            } else {
                try (PreparedStatement psDelete = conn.prepareStatement(sqlDeleteLicense)) {
                    psDelete.setInt(1, userId);
                    psDelete.executeUpdate();
                }
            }

            conn.commit();
        } catch (SQLException e) {
            if (conn != null) {
                conn.rollback();
            }
            throw e;
        } finally {
            if (conn != null) {
                conn.close();
            }
        }
    }

    public void showAllUsers() throws SQLException {
        String sql = "SELECT name, email, role FROM users";

        try (
                Connection conn = getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()
        ) {
            while (rs.next()) {
                System.out.println(rs.getString("name") + " | "
                        + rs.getString("email") + " | "
                        + rs.getString("role"));
            }
        }
    }

    public void deleteUser(String email) throws SQLException {
        String sql = "DELETE FROM users WHERE email = ?";

        try (
                Connection conn = getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)
        ) {
            ps.setString(1, email);
            ps.executeUpdate();
        }
    }

    public void addAdminIfNotExist() {
        String checkSql = "SELECT COUNT(*) FROM users WHERE role = 'ADMIN'";
        String insertSql = "INSERT INTO users(name, email, password, role, phone, created_at) VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection conn = getConnection()) {
            boolean adminExists = false;
            try (PreparedStatement ps = conn.prepareStatement(checkSql);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next() && rs.getInt(1) > 0) {
                    adminExists = true;
                }
            }

            if (!adminExists) {
                try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
                    ps.setString(1, "System Admin");
                    ps.setString(2, "admin@cabapp.com");
                    ps.setString(3, "e3fa7b6a38521c42392ddb0c367204b08e3c3408a3f491343854ae6ee98df232");
                    ps.setString(4, "ADMIN");
                    ps.setString(5, "1234567890");
                    ps.setLong(6, System.currentTimeMillis());
                    ps.executeUpdate();
                    System.out.println("[System] No Admin account found. Default admin created (admin@cabapp.com / admin123).");
                }
            }
        } catch (SQLException e) {
            System.err.println("[System Error] Database bootstrap failed: " + e.getMessage());
        }
    }

    public ResultSet getAllUsers(Connection conn) throws SQLException {
        String sql = "SELECT id, name, email, role, phone, created_at FROM users ORDER BY created_at DESC";
        return conn.prepareStatement(sql).executeQuery();
    }

    public void addBalance(int userId, double amount) throws SQLException {
        String sql = "UPDATE users SET balance = balance + ? WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDouble(1, amount);
            ps.setInt(2, userId);
            ps.executeUpdate();
        }
    }

    public void addBalance(int userId, double amount, Connection conn) throws SQLException {
        String sql = "UPDATE users SET balance = balance + ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDouble(1, amount);
            ps.setInt(2, userId);
            ps.executeUpdate();
        }
    }

    public void deductBalance(int userId, double amount, Connection conn) throws SQLException {
        // Double check balance inside the transaction to prevent overdrafts
        String checkSql = "SELECT balance FROM users WHERE id = ? FOR UPDATE";
        double currentBalance = 0;
        try (PreparedStatement psCheck = conn.prepareStatement(checkSql)) {
            psCheck.setInt(1, userId);
            try (ResultSet rs = psCheck.executeQuery()) {
                if (rs.next()) {
                    currentBalance = rs.getDouble("balance");
                }
            }
        }

        if (currentBalance < amount) {
            throw new SQLException("Insufficient balance: Need Rs " + amount + ", but user only has Rs " + currentBalance);
        }

        String sql = "UPDATE users SET balance = balance - ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDouble(1, amount);
            ps.setInt(2, userId);
            ps.executeUpdate();
        }
    }

    public void logTransaction(int userId, double amount, String type, Integer refId, Connection conn) throws SQLException {
        String sql = "INSERT INTO wallet_transactions(user_id, amount, transaction_type, reference_id, timestamp) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setDouble(2, amount);
            ps.setString(3, type.toUpperCase());
            if (refId != null) {
                ps.setInt(4, refId);
            } else {
                ps.setNull(4, java.sql.Types.INTEGER);
            }
            ps.setLong(5, System.currentTimeMillis());
            ps.executeUpdate();
        }
    }

    public ResultSet getTransactionHistory(int userId, Connection conn) throws SQLException {
        String sql = "SELECT * FROM wallet_transactions WHERE user_id = ? ORDER BY timestamp DESC";
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setInt(1, userId);
        return ps.executeQuery();
    }
}
