package controller;

import com.google.gson.Gson;
import dao.UserDAO;
import exception.UserNotFoundException;
import model.User;
import util.JWTUtil;
import util.PasswordUtil;

import javax.servlet.annotation.MultipartConfig;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;

@WebServlet(value = "/api/auth/*", loadOnStartup = 1)
@MultipartConfig
public class AuthServlet extends HttpServlet {

    @Override
    public void init() {
        new UserDAO().addAdminIfNotExist();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String path = req.getPathInfo();
        if (path == null) path = "/";
        
        if (path.equals("/me")) {
            User user = JWTUtil.getAuthenticatedUser(req);
            if (user == null) {
                JWTUtil.sendJson(resp, 401, "{\"success\": false, \"error\": \"Unauthorized\"}");
                return;
            }
            String json = new Gson().toJson(user);
            JWTUtil.sendJson(resp, 200, json);
        } else {
            JWTUtil.sendJson(resp, 404, "{\"success\": false, \"error\": \"Endpoint not found\"}");
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String path = req.getPathInfo();
        if (path == null) {
            path = "/";
        }
        
        if (path.equals("/login")) {
            String email = req.getParameter("email");
            String pswd = req.getParameter("password");
            try {
                User user = new UserDAO().findUser(email);
                if (PasswordUtil.verifyPassword(pswd, user.getPassword())) {
                    String token = JWTUtil.generateToken(email, user.getRole());
                    Cookie c = new Cookie("jwt_auth", token);
                    c.setPath("/");
                    c.setHttpOnly(true);
                    resp.addCookie(c);
                    JWTUtil.sendJson(resp, 200, "{\"success\": true, \"role\": \"" + user.getRole() + "\"}");
                } else {
                    JWTUtil.sendJson(resp, 401, "{\"success\": false, \"error\": \"Incorrect password\"}");
                }
            } catch (UserNotFoundException e) {
                JWTUtil.sendJson(resp, 404, "{\"success\": false, \"error\": \"User not found\"}");
            } catch (SQLException e) {
                JWTUtil.sendJson(resp, 500, "{\"success\": false, \"error\": \"Database error: " + JWTUtil.escapeJson(e.getMessage()) + "\"}");
            }

        } else if (path.equals("/signup")) {
            String name = req.getParameter("name");
            String email = req.getParameter("email");
            String password = req.getParameter("password");
            String role = req.getParameter("role");
            String phone = req.getParameter("phone");
            String Lnum = req.getParameter("licenseNo");
            
            if (email == null || !email.matches("^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$")) {
                JWTUtil.sendJson(resp, 400, "{\"success\": false, \"error\": \"Invalid email format\"}");
                return;
            }

            try {
                UserDAO userDAO = new UserDAO();
                if (userDAO.emailExists(email)) {
                    JWTUtil.sendJson(resp, 400, "{\"success\": false, \"error\": \"Email already registered\"}");
                    return;
                }
                
                String hashed_pswd = PasswordUtil.hashPassword(password);
                User user = new User(name, email, hashed_pswd, role, phone, Lnum);
                userDAO.saveUser(user);
                JWTUtil.sendJson(resp, 200, "{\"success\": true}");
            } catch (SQLException e) {
                JWTUtil.sendJson(resp, 500, "{\"success\": false, \"error\": \"Database error: " + JWTUtil.escapeJson(e.getMessage()) + "\"}");
            }
        } else if (path.equals("/logout")) {
            Cookie killCookie = new Cookie("jwt_auth", "");
            killCookie.setMaxAge(0);
            killCookie.setPath("/");
            resp.addCookie(killCookie);
            JWTUtil.sendJson(resp, 200, "{\"success\": true}");
        } else {
            JWTUtil.sendJson(resp, 404, "{\"success\": false, \"error\": \"Endpoint not found\"}");
        }
    }
}
