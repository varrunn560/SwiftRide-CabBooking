package controller;

import model.User;
import util.JWTUtil;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

@WebServlet(urlPatterns = {
    "/dashboard", "/history", "/wallet", "/complaints", 
    "/pending-rides", "/active-rides", 
    "/admin-dashboard", "/support-dashboard",
    "/login", "/signup", "/register"
})
public class NavigationServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String path = req.getServletPath();
        
        // Allow unauthenticated access to login/signup pages
        if (path.equals("/login")) {
            req.getRequestDispatcher("/login.html").forward(req, resp);
            return;
        } else if (path.equals("/signup") || path.equals("/register")) {
            req.getRequestDispatcher("/signup.html").forward(req, resp);
            return;
        }

        User user = JWTUtil.getAuthenticatedUser(req);
        if (user == null) {
            resp.sendRedirect("login"); // Use clean login URL redirect
            return;
        }

        String role = user.getRole();

        if ("USER".equals(role)) {
            if (path.equals("/dashboard")) {
                req.getRequestDispatcher("/user-book.html").forward(req, resp);
                return;
            } else if (path.equals("/history")) {
                req.getRequestDispatcher("/user-history.html").forward(req, resp);
                return;
            } else if (path.equals("/wallet")) {
                req.getRequestDispatcher("/user-wallet.html").forward(req, resp);
                return;
            } else if (path.equals("/complaints")) {
                req.getRequestDispatcher("/user-complaints.html").forward(req, resp);
                return;
            }
        } else if ("DRIVER".equals(role)) {
            if (path.equals("/pending-rides")) {
                req.getRequestDispatcher("/driver-pending.html").forward(req, resp);
                return;
            } else if (path.equals("/active-rides")) {
                req.getRequestDispatcher("/driver-active.html").forward(req, resp);
                return;
            }
        } else if ("ADMIN".equals(role)) {
            if (path.equals("/admin-dashboard")) {
                req.getRequestDispatcher("/admin.html").forward(req, resp);
                return;
            }
        } else if ("SUPPORT".equals(role)) {
            if (path.equals("/support-dashboard")) {
                req.getRequestDispatcher("/support.html").forward(req, resp);
                return;
            }
        }

        // Fallback for unauthorized pages
        req.getRequestDispatcher("/access-denied.html").forward(req, resp);
    }
}
