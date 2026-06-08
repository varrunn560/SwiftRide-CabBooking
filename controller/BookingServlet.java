package controller;

import config.DBConnection;
import dao.RideDAO;
import model.Ride;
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

@WebServlet("/api/bookings/*")
@MultipartConfig
public class BookingServlet extends HttpServlet {

    private String serializeBookings(ResultSet rs) throws SQLException {
        StringBuilder json = new StringBuilder("[");
        boolean first = true;
        while (rs.next()) {
            if (!first) {
                json.append(",");
            }
            first = false;

            json.append("{")
                    .append("\"id\":").append(rs.getInt("id")).append(",")
                    .append("\"source\":\"").append(JWTUtil.escapeJson(rs.getString("source"))).append("\",")
                    .append("\"destination\":\"").append(JWTUtil.escapeJson(rs.getString("destination"))).append("\",")
                    .append("\"distance\":").append(rs.getDouble("distance")).append(",")
                    .append("\"fare\":").append(rs.getDouble("fare")).append(",")
                    .append("\"status\":\"").append(JWTUtil.escapeJson(rs.getString("status"))).append("\"")
                    .append("}");
        }
        json.append("]");
        return json.toString();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String path = req.getPathInfo();
        if (path == null) {
            path = "/";
        }
        
        User user = JWTUtil.getAuthenticatedUser(req);
        if (user == null) {
            JWTUtil.sendJson(resp, 401, "{\"success\": false, \"error\": \"Unauthorized\"}");
            return;
        }
        
        if (path.equals("/")) {
            try (Connection conn = DBConnection.getConnection()) {
                ResultSet rs;
                if (user.getRole().equals("USER")) {
                    rs = new RideDAO().getHistoricalBookings(user.getId(), conn);
                } else if (user.getRole().equals("DRIVER")) {
                    rs = new RideDAO().getPendingBookings(conn);
                } else {
                    rs = new RideDAO().getAllBookings(conn);
                }
                JWTUtil.sendJson(resp, 200, serializeBookings(rs));
            } catch (SQLException e) {
                JWTUtil.sendJson(resp, 500, "{\"success\": false, \"error\": \"Database error: " + JWTUtil.escapeJson(e.getMessage()) + "\"}");
            }
            
        } else if (path.equals("/my-accepted")) {
            if (!"DRIVER".equals(user.getRole())) {
                JWTUtil.sendJson(resp, 403, "{\"success\": false, \"error\": \"Drivers only\"}");
                return;
            }
            
            try (Connection conn = DBConnection.getConnection()) {
                ResultSet rs = new RideDAO().getDriverBookings(user.getId(), conn);
                JWTUtil.sendJson(resp, 200, serializeBookings(rs));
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
        if (path == null) {
            path = "/";
        }
        User user = JWTUtil.getAuthenticatedUser(req);
        if (user == null) {
            JWTUtil.sendJson(resp, 401, "{\"success\": false, \"error\": \"Unauthorized. Please login first.\"}");
            return;
        }
        
        if (path.equals("/book")) {
            if (!"USER".equals(user.getRole())) {
                JWTUtil.sendJson(resp, 403, "{\"success\": false, \"error\": \"Unauthorized. Only passengers can book rides.\"}");
                return;
            }

            String srcParam = req.getParameter("src");
            String destParam = req.getParameter("dest");
            String rideTypeParam = req.getParameter("rideType");
            String passengersParam = req.getParameter("passengers");

            if (srcParam == null || destParam == null) {
                JWTUtil.sendJson(resp, 400, "{\"success\": false, \"error\": \"Missing src or dest parameter\"}");
                return;
            }

            try {
                int src = Integer.parseInt(srcParam);
                int dest = Integer.parseInt(destParam);
                
                String[] shortest = util.Graph.findShortestRoute(src, dest);
                double distance = Double.parseDouble(shortest[0]);
                String routePath = shortest[1];
                String sourceName = util.Graph.getLocation(src);
                String destName = util.Graph.getLocation(dest);

                String rideType = (rideTypeParam != null) ? rideTypeParam.toUpperCase() : "CAB";
                int passengers = 1;
                if (passengersParam != null) {
                    try {
                        passengers = Integer.parseInt(passengersParam);
                    } catch (NumberFormatException ignored) {}
                }

                double ratePerKm = 12.0;
                if ("BIKE".equals(rideType)) {
                    ratePerKm = 7.0;
                } else if ("AUTO".equals(rideType)) {
                    ratePerKm = 10.0;
                }
                double fare = distance * ratePerKm;

                // Enforce wallet balance check
                dao.UserDAO userDAO = new dao.UserDAO();
                model.User latestUser = userDAO.findUserById(user.getId());
                if (latestUser.getBalance() < fare) {
                    JWTUtil.sendJson(resp, 400, "{\"success\": false, \"error\": \"Insufficient wallet balance. Fare: Rs " + String.format("%.2f", fare) + ", Balance: Rs " + String.format("%.2f", latestUser.getBalance()) + ". Please recharge your wallet first.\"}");
                    return;
                }

                Ride ride = new Ride(user.getId(), sourceName, destName, routePath, distance, fare, rideType, passengers);

                new RideDAO().bookRide(ride);
                JWTUtil.sendJson(resp, 200, "{\"success\": true, \"route\": \"" + JWTUtil.escapeJson(routePath) + "\", \"distance\": " + distance + ", \"fare\": " + fare + "}");
            } catch (NumberFormatException e) {
                JWTUtil.sendJson(resp, 400, "{\"success\": false, \"error\": \"src and dest must be integers\"}");
            } catch (exception.UserNotFoundException e) {
                JWTUtil.sendJson(resp, 404, "{\"success\": false, \"error\": \"User profile not found\"}");
            } catch (SQLException e) {
                JWTUtil.sendJson(resp, 500, "{\"success\": false, \"error\": \"Database error: " + JWTUtil.escapeJson(e.getMessage()) + "\"}");
            }
            
        } else if (path.equals("/accept")) {
            if (!"DRIVER".equals(user.getRole())) {
                JWTUtil.sendJson(resp, 403, "{\"success\": false, \"error\": \"Drivers only\"}");
                return;
            }

            String bookingIdStr = req.getParameter("bookingId");
            if (bookingIdStr == null) {
                JWTUtil.sendJson(resp, 400, "{\"success\": false, \"error\": \"bookingId required\"}");
                return;
            }

            try {
                int bookingId = Integer.parseInt(bookingIdStr);
                new RideDAO().updateRideStatus(bookingId, "ACCEPTED", user.getEmail());
                JWTUtil.sendJson(resp, 200, "{\"success\": true}");
            } catch (NumberFormatException e) {
                JWTUtil.sendJson(resp, 400, "{\"success\": false, \"error\": \"bookingId must be a number\"}");
            } catch (SQLException e) {
                JWTUtil.sendJson(resp, 500, "{\"success\": false, \"error\": \"" + JWTUtil.escapeJson(e.getMessage()) + "\"}");
            }
            
        } else if (path.equals("/update-status")) {
            if (!"DRIVER".equals(user.getRole())) {
                JWTUtil.sendJson(resp, 403, "{\"success\": false, \"error\": \"Drivers only\"}");
                return;
            }

            String bookingIdStr = req.getParameter("bookingId");
            String status = req.getParameter("status");
            if (bookingIdStr == null || status == null) {
                JWTUtil.sendJson(resp, 400, "{\"success\": false, \"error\": \"bookingId and status required\"}");
                return;
            }

            try {
                int bookingId = Integer.parseInt(bookingIdStr);
                new RideDAO().updateRideStatus(bookingId, status.toUpperCase(), user.getEmail());
                JWTUtil.sendJson(resp, 200, "{\"success\": true}");
            } catch (NumberFormatException e) {
                JWTUtil.sendJson(resp, 400, "{\"success\": false, \"error\": \"bookingId must be a number\"}");
            } catch (SQLException e) {
                JWTUtil.sendJson(resp, 500, "{\"success\": false, \"error\": \"" + JWTUtil.escapeJson(e.getMessage()) + "\"}");
            }
        } else {
            JWTUtil.sendJson(resp, 404, "{\"success\": false, \"error\": \"Endpoint not found\"}");
        }
    }
}