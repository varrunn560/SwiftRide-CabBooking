package config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DBConnection {
    private static final String URL = "jdbc:mysql://localhost:3306/cabapp";
    private static final String USERNAME = "root";
    private static final String PASSWORD = "Varun@2006";

    private DBConnection() {
    }

    public static Connection getConnection() throws SQLException {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("MySQL JDBC driver not found. Add mysql-connector jar to classpath.", e);
        }

        return DriverManager.getConnection(URL, USERNAME, PASSWORD);
    }
}
