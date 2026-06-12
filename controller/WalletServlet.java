package controller;

import dao.UserDAO;
import exception.UserNotFoundException;
import model.User;
import model.ApiResponse;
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
            JWTUtil.sendJson(resp, 401, new ApiResponse(false, null, "Unauthorized").toJson());
            return;
        }

        if (path.equals("/balance")) {
            try {
                User latestUser = new UserDAO().findUserById(user.getId());
                JWTUtil.sendJson(resp, 200, new ApiResponse(true, latestUser.getBalance()).toJson());
            } catch (UserNotFoundException | SQLException e) {
                JWTUtil.sendJson(resp, 500, new ApiResponse(false, null, "Database error: " + e.getMessage()).toJson());
            }
        } else if (path.equals("/transactions")) {
            try (java.sql.Connection conn = config.DBConnection.getConnection()) {
                UserDAO userDAO = new UserDAO();
                try (java.sql.ResultSet rs = userDAO.getTransactionHistory(user.getId(), conn)) {
                    java.util.List<model.WalletTransaction> list = new java.util.ArrayList<>();
                    while (rs.next()) {
                        long epochMs = rs.getLong("timestamp");
                        String formattedDate = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm").format(new java.util.Date(epochMs));
                        
                        int refVal = rs.getInt("reference_id");
                        Integer refId = rs.wasNull() ? null : refVal;
                        
                        list.add(new model.WalletTransaction(
                            rs.getInt("id"),
                            rs.getDouble("amount"),
                            rs.getString("transaction_type"),
                            refId,
                            formattedDate
                        ));
                    }
                    JWTUtil.sendJson(resp, 200, model.WalletTransaction.toJson(list));
                }
            } catch (SQLException e) {
                JWTUtil.sendJson(resp, 500, new ApiResponse(false, null, "Database error: " + e.getMessage()).toJson());
            }
        } else {
            JWTUtil.sendJson(resp, 404, new ApiResponse(false, null, "Endpoint not found").toJson());
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String path = req.getPathInfo();
        if (path == null) path = "/";

        User user = JWTUtil.getAuthenticatedUser(req);
        if (user == null) {
            JWTUtil.sendJson(resp, 401, new ApiResponse(false, null, "Unauthorized").toJson());
            return;
        }

        if (path.equals("/add")) {
            String amountStr = req.getParameter("amount");
            if (amountStr == null || amountStr.trim().isEmpty()) {
                JWTUtil.sendJson(resp, 400, new ApiResponse(false, null, "Amount required").toJson());
                return;
            }

            try {
                double amount = Double.parseDouble(amountStr);
                if (amount <= 0) {
                    JWTUtil.sendJson(resp, 400, new ApiResponse(false, null, "Amount must be greater than zero").toJson());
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

                JWTUtil.sendJson(resp, 200, new ApiResponse(true, latestUser.getBalance()).toJson());
            } catch (NumberFormatException e) {
                JWTUtil.sendJson(resp, 400, new ApiResponse(false, null, "Amount must be a valid number").toJson());
            } catch (UserNotFoundException | SQLException e) {
                JWTUtil.sendJson(resp, 500, new ApiResponse(false, null, "Database error: " + e.getMessage()).toJson());
            }
        } else {
            JWTUtil.sendJson(resp, 404, new ApiResponse(false, null, "Endpoint not found").toJson());
        }
    }
}
