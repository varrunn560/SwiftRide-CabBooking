package dao;

import config.DBConnection;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;

public class BaseDAO {
    protected Connection getConnection() throws SQLException {
        return DBConnection.getConnection();
    }

}
