package controller;

import com.google.gson.Gson;
import dao.UserDAO;
import exception.UserNotFoundException;
import model.User;
import util.JWTUtil;

import javax.servlet.annotation.MultipartConfig;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;

@WebServlet("/api/wallet/*")
@MultipartConfig
public class WalletServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String path = req.getPathInfo();
        if (path == null) path = "/";

        User user = JWTUtil.getAuthenticatedUser(req);
        if (user == null) {
            JWTUtil.sendJson(resp, 401, "{\"success\": false, \"error\": \"Unauthorized\"}");
            return;
        }

        if (path.equals("/balance")) {
            try {
                User latestUser = new UserDAO().findUserById(user.getId());
                JWTUtil.sendJson(resp, 200, "{\"success\": true, \"balance\": " + latestUser.getBalance() + "}");
            } catch (UserNotFoundException | SQLException e) {
                JWTUtil.sendJson(resp, 500, "{\"success\": false, \"error\": \"Database error: " + JWTUtil.escapeJson(e.getMessage()) + "\"}");
            }
        } else if (path.equals("/transactions")) {
            try (java.sql.Connection conn = config.DBConnection.getConnection()) {
                UserDAO userDAO = new UserDAO();
                try (java.sql.ResultSet rs = userDAO.getTransactionHistory(user.getId(), conn)) {
                    StringBuilder json = new StringBuilder("[");
                    boolean first = true;
                    while (rs.next()) {
                        if (!first) json.append(",");
                        first = false;
                        
                        long epochMs = rs.getLong("timestamp");
                        String formattedDate = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm").format(new java.util.Date(epochMs));
                        
                        int refIdVal = rs.getInt("reference_id");
                        String refIdStr = rs.wasNull() ? "null" : String.valueOf(refIdVal);

                        json.append("{")
                                .append("\"id\":").append(rs.getInt("id")).append(",")
                                .append("\"amount\":").append(rs.getDouble("amount")).append(",")
                                .append("\"type\":\"").append(JWTUtil.escapeJson(rs.getString("transaction_type"))).append("\",")
                                .append("\"referenceId\":").append(refIdStr).append(",")
                                .append("\"time\":\"").append(formattedDate).append("\"")
                                .append("}");
                    }
                    json.append("]");
                    JWTUtil.sendJson(resp, 200, json.toString());
                }
            } catch (SQLException e) {
                JWTUtil.sendJson(resp, 500, "{\"success\": false, \"error\": \"Database error: " + JWTUtil.escapeJson(e.getMessage()) + "\"}");
            }
        } else {
            JWTUtil.sendJson(resp, 404, "{\"success\": false, \"error\": \"Endpoint not found\"}");
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String path = req.getPathInfo();
        if (path == null) path = "/";

        User user = JWTUtil.getAuthenticatedUser(req);
        if (user == null) {
            JWTUtil.sendJson(resp, 401, "{\"success\": false, \"error\": \"Unauthorized\"}");
            return;
        }

        if (path.equals("/add")) {
            String amountStr = req.getParameter("amount");
            if (amountStr == null || amountStr.trim().isEmpty()) {
                JWTUtil.sendJson(resp, 400, "{\"success\": false, \"error\": \"Amount required\"}");
                return;
            }

            try {
                double amount = Double.parseDouble(amountStr);
                if (amount <= 0) {
                    JWTUtil.sendJson(resp, 400, "{\"success\": false, \"error\": \"Amount must be greater than zero\"}");
                    return;
                }

                UserDAO userDAO = new UserDAO();
                try (java.sql.Connection conn = config.DBConnection.getConnection()) {
                    conn.setAutoCommit(false);
                    try {
                        userDAO.addBalance(user.getId(), amount, conn);
                        userDAO.logTransaction(user.getId(), amount, "RECHARGE", null, conn);
                        conn.commit();
                    } catch (SQLException e) {
                        conn.rollback();
                        throw e;
                    }
                }
                User latestUser = userDAO.findUserById(user.getId());

                JWTUtil.sendJson(resp, 200, "{\"success\": true, \"balance\": " + latestUser.getBalance() + "}");
            } catch (NumberFormatException e) {
                JWTUtil.sendJson(resp, 400, "{\"success\": false, \"error\": \"Amount must be a valid number\"}");
            } catch (UserNotFoundException | SQLException e) {
                JWTUtil.sendJson(resp, 500, "{\"success\": false, \"error\": \"Database error: " + JWTUtil.escapeJson(e.getMessage()) + "\"}");
            }
        } else {
            JWTUtil.sendJson(resp, 404, "{\"success\": false, \"error\": \"Endpoint not found\"}");
        }
    }
}
