package controller;

import util.Graph;
import util.JWTUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;

@WebServlet(urlPatterns = {"/api/routes", "/api/locations"})
public class RouteServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String path = req.getServletPath();
        
        if (path.equals("/api/locations")) {
            java.util.List<model.Location> list = new java.util.ArrayList<>();
            for (int i = 0; i < Graph.locationCount(); i++) {
                list.add(new model.Location(i, Graph.getLocation(i)));
            }
            JWTUtil.sendJson(resp, 200, model.Location.toJson(list));
            
        } else if (path.equals("/api/routes")) {
            String srcParam = req.getParameter("src");
            String destParam = req.getParameter("dest");

            if (srcParam == null || destParam == null) {
                JWTUtil.sendJson(resp, 400, "{\"success\": false, \"error\": \"Missing src or dest parameter\"}");
                return;
            }

            try {
                int src = Integer.parseInt(srcParam);
                int dest = Integer.parseInt(destParam);
                
                List<String[]> routes = Graph.getRouteOptions(src, dest);
                
                java.util.List<model.RouteOption> list = new java.util.ArrayList<>();
                for (String[] r : routes) {
                    list.add(new model.RouteOption(r[0], r[1], r[2]));
                }
                JWTUtil.sendJson(resp, 200, model.RouteOption.toJson(list));

                
            } catch (NumberFormatException e) {
                JWTUtil.sendJson(resp, 400, "{\"success\": false, \"error\": \"src and dest must be integers\"}");
            }
        } else {
            JWTUtil.sendJson(resp, 404, "{\"success\": false, \"error\": \"Endpoint not found\"}");
        }
    }
}