package controller;

import config.DBConnection;
import dao.ComplaintDAO;
import model.Complaint;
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

@WebServlet("/api/complaints/*")
@MultipartConfig
public class ComplaintServlet extends HttpServlet {

    private String formatDate(long epoch) {
        return new java.text.SimpleDateFormat("dd MMM yyyy, hh:mm a").format(new java.util.Date(epoch));
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String path = req.getPathInfo();
        if (path == null) path = "/";

        User user = JWTUtil.getAuthenticatedUser(req);
        if (user == null) {
            JWTUtil.sendJson(resp, 401, "{\"success\": false, \"error\": \"Unauthorized\"}");
            return;
        }

        if (path.equals("/")) {
            if ("DRIVER".equals(user.getRole())) {
                JWTUtil.sendJson(resp, 403, "{\"success\": false, \"error\": \"Unauthorized. Drivers cannot view complaints.\"}");
                return;
            }

            try (Connection conn = DBConnection.getConnection()) {
                ResultSet rs;
                
                if ("USER".equals(user.getRole())) {
                    rs = new ComplaintDAO().getUserComplaints(user.getId(), conn);
                } else {
                    rs = new ComplaintDAO().getAllComplaints(conn);
                }

                StringBuilder json = new StringBuilder("[");
                boolean first = true;

                while (rs.next()) {
                    if (!first) {
                        json.append(",");
                    }
                    first = false;

                    json.append("{")
                            .append("\"id\":").append(rs.getInt("id")).append(",")
                            .append("\"description\":\"").append(JWTUtil.escapeJson(rs.getString("description"))).append("\",")
                            .append("\"status\":\"").append(JWTUtil.escapeJson(rs.getString("status"))).append("\",");
                    
                    try {
                        String userEmail = rs.getString("user_email");
                        json.append("\"userEmail\":" + (userEmail == null ? "null" : "\"" + JWTUtil.escapeJson(userEmail) + "\"") + ",");
                    } catch (Exception e) {
                        json.append("\"userEmail\":null,");
                    }
                    
                    json.append("\"time\":\"").append(formatDate(rs.getLong("timestamp"))).append("\"")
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
        if (user == null) {
            JWTUtil.sendJson(resp, 401, "{\"success\": false, \"error\": \"Unauthorized. Please login first.\"}");
            return;
        }

        if (path.equals("/file")) {
            if (!"USER".equals(user.getRole())) {
                JWTUtil.sendJson(resp, 403, "{\"success\": false, \"error\": \"Unauthorized. Only passengers can file complaints.\"}");
                return;
            }

            String description = req.getParameter("description");
            if (description == null || description.trim().isEmpty()) {
                JWTUtil.sendJson(resp, 400, "{\"success\": false, \"error\": \"Description is required\"}");
                return;
            }

            try {
                new ComplaintDAO().saveComplaint(new Complaint(user.getId(), description.trim()));
                JWTUtil.sendJson(resp, 200, "{\"success\": true, \"message\": \"Complaint filed successfully.\"}");
            } catch (SQLException e) {
                JWTUtil.sendJson(resp, 500, "{\"success\": false, \"error\": \"Failed to file complaint: " + JWTUtil.escapeJson(e.getMessage()) + "\"}");
            }

        } else if (path.equals("/close")) {
            if (!"SUPPORT".equals(user.getRole()) && !"ADMIN".equals(user.getRole())) {
                JWTUtil.sendJson(resp, 403, "{\"success\": false, \"error\": \"Unauthorized. Support or Admins only.\"}");
                return;
            }

            String complaintIdStr = req.getParameter("complaintId");
            if (complaintIdStr == null) {
                JWTUtil.sendJson(resp, 400, "{\"success\": false, \"error\": \"complaintId required\"}");
                return;
            }

            try {
                int complaintId = Integer.parseInt(complaintIdStr);
                new ComplaintDAO().closeComplaint(complaintId);
                JWTUtil.sendJson(resp, 200, "{\"success\": true}");
            } catch (NumberFormatException e) {
                JWTUtil.sendJson(resp, 400, "{\"success\": false, \"error\": \"complaintId must be a number\"}");
            } catch (SQLException e) {
                JWTUtil.sendJson(resp, 500, "{\"success\": false, \"error\": \"Database error: " + JWTUtil.escapeJson(e.getMessage()) + "\"}");
            }
        } else {
            JWTUtil.sendJson(resp, 404, "{\"success\": false, \"error\": \"Endpoint not found\"}");
        }
    }
}
