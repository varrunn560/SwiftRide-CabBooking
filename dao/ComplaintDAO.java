package dao;

import model.Complaint;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class ComplaintDAO extends BaseDAO {
    public void saveComplaint(Complaint complaint) throws SQLException {
        String sql = "INSERT INTO complaints(user_id, description, status, timestamp) VALUES (?, ?, ?, ?)";

        try (
            Connection conn = getConnection();
            PreparedStatement ps = conn.prepareStatement(sql)
        ) {
            ps.setInt(1, complaint.getUserId());
            ps.setString(2, complaint.getDescription());
            ps.setString(3, "OPEN");
            ps.setLong(4, System.currentTimeMillis());
            ps.executeUpdate();
        }
    }

    public void showUserComplaints(String email) throws SQLException {
        String sql = "SELECT c.*, u.email AS user_email "
            + "FROM complaints c "
            + "JOIN users u ON c.user_id = u.id "
            + "WHERE u.email = ? "
            + "ORDER BY c.timestamp DESC";

        try (
            Connection conn = getConnection();
            PreparedStatement ps = conn.prepareStatement(sql)
        ) {
            ps.setString(1, email);

            try (ResultSet rs = ps.executeQuery()) {
                printComplaints(rs);
            }
        }
    }

    public void showAllComplaints() throws SQLException {
        String sql = "SELECT c.*, u.email AS user_email "
            + "FROM complaints c "
            + "JOIN users u ON c.user_id = u.id "
            + "ORDER BY c.timestamp DESC";

        try (
            Connection conn = getConnection();
            PreparedStatement ps = conn.prepareStatement(sql);
            ResultSet rs = ps.executeQuery()
        ) {
            printComplaints(rs);
        }
    }

    public void closeComplaint(int complaintId) throws SQLException {
        String sql = "UPDATE complaints SET status = 'CLOSED' WHERE id = ?";

        try (
            Connection conn = getConnection();
            PreparedStatement ps = conn.prepareStatement(sql)
        ) {
            ps.setInt(1, complaintId);
            ps.executeUpdate();
        }
    }

    public ResultSet getUserComplaints(int userId, Connection conn) throws SQLException {
        String sql = "SELECT * FROM complaints WHERE user_id = ? ORDER BY timestamp DESC";
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setInt(1, userId);
        return ps.executeQuery();
    }

    public ResultSet getAllComplaints(Connection conn) throws SQLException {
        String sql = "SELECT c.*, u.email AS user_email " +
                     "FROM complaints c " +
                     "JOIN users u ON c.user_id = u.id " +
                     "ORDER BY c.timestamp DESC";
        return conn.prepareStatement(sql).executeQuery();
    }

    private void printComplaints(ResultSet rs) throws SQLException {
        boolean empty = true;

        while (rs.next()) {
            System.out.println("Complaint Id: " + rs.getInt("id"));
            System.out.println("User: " + rs.getString("user_email"));
            System.out.println("Issue: " + rs.getString("description"));
            System.out.println("Status: " + rs.getString("status"));
            if (hasColumn(rs, "timestamp")) {
                long epochMs = rs.getLong("timestamp");
                String formattedDate = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date(epochMs));
                System.out.println("Time: " + formattedDate);
            }
            System.out.println("----------------------------");
            empty = false;
        }

        if (empty) {
            System.out.println("No complaints found.");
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
}
