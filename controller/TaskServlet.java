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
            java.util.List<model.Task> list = new java.util.ArrayList<>();
            while (rs.next()) {
                list.add(new model.Task(
                    rs.getInt("id"),
                    rs.getString("task"),
                    rs.getString("status")
                ));
            }
            resp.setContentType("application/json");
            resp.setCharacterEncoding("UTF-8");
            resp.getWriter().write(model.Task.toJson(list));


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