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
            StringBuilder json = new StringBuilder("[");
            boolean first = true;
            
            for (int i = 0; i < Graph.locationCount(); i++) {
                if (!first) {
                    json.append(",");
                }
                first = false;
                
                json.append("{\"index\":").append(i)
                    .append(",\"name\":\"").append(JWTUtil.escapeJson(Graph.getLocation(i))).append("\"}");
            }
            json.append("]");
            JWTUtil.sendJson(resp, 200, json.toString());
            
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
                
                StringBuilder json = new StringBuilder("[");
                for (int i = 0; i < routes.size(); i++) {
                    if (i > 0) {
                        json.append(",");
                    }
                    String[] r = routes.get(i);
                    json.append("{\"distance\":\"").append(JWTUtil.escapeJson(r[0])).append("\"")
                        .append(",\"path\":\"").append(JWTUtil.escapeJson(r[1])).append("\"")
                        .append(",\"reason\":\"").append(JWTUtil.escapeJson(r[2])).append("\"}");
                }
                json.append("]");
                JWTUtil.sendJson(resp, 200, json.toString());
                
            } catch (NumberFormatException e) {
                JWTUtil.sendJson(resp, 400, "{\"success\": false, \"error\": \"src and dest must be integers\"}");
            }
        } else {
            JWTUtil.sendJson(resp, 404, "{\"success\": false, \"error\": \"Endpoint not found\"}");
        }
    }
}