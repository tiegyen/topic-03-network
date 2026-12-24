package com.course.registration.server.security;

import java.security.GeneralSecurityException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

import com.course.registration.server.database.DatabaseConnection;

public class UserPasswordSetup {

    public static void main(String[] args) {

        String sql = """
                UPDATE users
                SET password_hash = ?
                WHERE username = ?
                """;

        String[][] accounts = {
                {"admin01", "admin123"},
                {"student01", "student123"},
                {"student02", "student456"}
        };

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            for (String[] account : accounts) {

                String username = account[0];
                String password = account[1];

                String passwordHash =
                        PasswordUtil.hashPassword(password);

                statement.setString(1, passwordHash);
                statement.setString(2, username);

                int rowsUpdated = statement.executeUpdate();

                System.out.println(
                        username + " - Updated rows: " + rowsUpdated
                );
            }

        } catch (SQLException | GeneralSecurityException e) {
            e.printStackTrace();
        }
    }
}