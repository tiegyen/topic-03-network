package com.course.registration.server.database;
import java.sql.Connection;
import java.sql.SQLException;

public class DatabaseConnectionTest {
    
    public static void main(String[] args) throws SQLException
    {
        try (Connection connection = DatabaseConnection.getConnection())
        {
            if (connection != null)
            {
                System.out.println("Database connection successfully");
            }
        }
        catch (SQLException e)
        {
            e.printStackTrace();
        }
    }

}
