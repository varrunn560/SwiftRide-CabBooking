package controller;

import config.DBConnection;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

@WebServlet("/tasks")
public class TaskServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        try (Connection con = DBConnection.getConnection()) {
            PreparedStatement ps = con.prepareStatement("SELECT * FROM tasks");
            ResultSet rs = ps.executeQuery();
            StringBuilder json=new StringBuilder();
            json.append("[");
            boolean first=true;
            //[{"id":1,"title":"Read Book","status":"PENDING"},{"id":2,"title":"Code Java","status":"PENDING"}]
            while(rs.next()){
                if(!first) json.append(",");
                first=false;
                json.append("{");
                json.append("\"id\"").append(":").append(rs.getInt("id")).append(",");
                json.append("\"title\"").append(":\"").append(rs.getString("task")).append("\",");
                json.append("\"status\"").append(":\"").append(rs.getString("status")).append("\"");
                json.append("}");

            }
            json.append("]");
            resp.setContentType("application/json");
            resp.setCharacterEncoding("UTF-8");
            resp.getWriter().write(json.toString());

        } catch (SQLException e) {
            resp.sendError(500, "DB error: " + e.getMessage());
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String name=req.getParameter("title");
        try(Connection conn=DBConnection.getConnection()){
            String stmt="INSERT INTO tasks(task) VALUE(?)";

            PreparedStatement ps=conn.prepareStatement(stmt);
            ps.setString(1,name);
            int rs=ps.executeUpdate();
            String response="{\"successfull\":true}";
            resp.getWriter().write(response);
        }
        catch (SQLException e){
            resp.sendError(500,"DB error: " + e.getMessage());
        }
    }
}