package controller;

import config.DBConnection;
import dao.UserDAO;
import model.User;
import util.JWTUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.MultipartConfig;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;

@WebServlet("/api/admin/*")
@MultipartConfig
public class AdminServlet extends HttpServlet {

    private String formatDate(long epoch) {
        return new java.text.SimpleDateFormat("dd MMM yyyy, hh:mm a").format(new java.util.Date(epoch));
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String path = req.getPathInfo();
        if (path == null) path = "/";

        User user = JWTUtil.getAuthenticatedUser(req);
        if (user == null || !"ADMIN".equals(user.getRole())) {
            JWTUtil.sendJson(resp, 403, "{\"success\": false, \"error\": \"Admins only\"}");
            return;
        }

        if (path.equals("/users")) {
            try (Connection conn = DBConnection.getConnection()) {
                ResultSet rs = new UserDAO().getAllUsers(conn);

                StringBuilder json = new StringBuilder("[");
                boolean first = true;

                while (rs.next()) {
                    if (!first) {
                        json.append(",");
                    }
                    first = false;

                    json.append("{")
                            .append("\"id\":").append(rs.getInt("id")).append(",")
                            .append("\"name\":\"").append(JWTUtil.escapeJson(rs.getString("name"))).append("\",")
                            .append("\"email\":\"").append(JWTUtil.escapeJson(rs.getString("email"))).append("\",")
                            .append("\"role\":\"").append(JWTUtil.escapeJson(rs.getString("role"))).append("\",")
                            .append("\"phone\":" + (rs.getString("phone") == null ? "null" : "\"" + JWTUtil.escapeJson(rs.getString("phone")) + "\"") + ",")
                            .append("\"time\":\"").append(formatDate(rs.getLong("created_at"))).append("\"")
                            .append("}");
                }
                json.append("]");
                JWTUtil.sendJson(resp, 200, json.toString());
                
            } catch (SQLException e) {
                JWTUtil.sendJson(resp, 500, "{\"success\": false, \"error\": \"Database error: " + JWTUtil.escapeJson(e.getMessage()) + "\"}");
            }
        } else {
            JWTUtil.sendJson(resp, 404, "{\"success\": false, \"error\": \"Endpoint not found\"}");
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String path = req.getPathInfo();
        if (path == null) path = "/";

        User user = JWTUtil.getAuthenticatedUser(req);
        if (user == null || !"ADMIN".equals(user.getRole())) {
            JWTUtil.sendJson(resp, 403, "{\"success\": false, \"error\": \"Unauthorized. Admins only.\"}");
            return;
        }

        if (path.equals("/users/update-role")) {
            String email = req.getParameter("email");
            String role = req.getParameter("role");

            if (email == null || role == null || email.trim().isEmpty() || role.trim().isEmpty()) {
                JWTUtil.sendJson(resp, 400, "{\"success\": false, \"error\": \"email and role required\"}");
                return;
            }

            try {
                new UserDAO().updateRole(email.trim(), role.trim().toUpperCase());
                JWTUtil.sendJson(resp, 200, "{\"success\": true}");
            } catch (SQLException e) {
                JWTUtil.sendJson(resp, 500, "{\"success\": false, \"error\": \"Failed to update role: " + JWTUtil.escapeJson(e.getMessage()) + "\"}");
            }

        } else if (path.equals("/users/delete")) {
            String email = req.getParameter("email");

            if (email == null || email.trim().isEmpty()) {
                JWTUtil.sendJson(resp, 400, "{\"success\": false, \"error\": \"email required\"}");
                return;
            }

            if (email.trim().equalsIgnoreCase(user.getEmail())) {
                JWTUtil.sendJson(resp, 400, "{\"success\": false, \"error\": \"Cannot delete yourself\"}");
                return;
            }

            try {
                new UserDAO().deleteUser(email.trim());
                JWTUtil.sendJson(resp, 200, "{\"success\": true}");
            } catch (SQLException e) {
                JWTUtil.sendJson(resp, 500, "{\"success\": false, \"error\": \"Failed to delete user: " + JWTUtil.escapeJson(e.getMessage()) + "\"}");
            }
        } else {
            JWTUtil.sendJson(resp, 404, "{\"success\": false, \"error\": \"Endpoint not found\"}");
        }
    }
}
