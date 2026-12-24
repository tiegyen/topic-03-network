package com.course.registration.server.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

import com.course.registration.common.model.User;
import com.course.registration.server.database.DatabaseConnection;

public class UserDao {

    public Optional<User> findByUsername(String username) throws SQLException {

        String sql = """
                SELECT user_id, username, password_hash, is_active, role
                FROM users
                WHERE username = ?
                """;

        try (
            Connection connection = DatabaseConnection.getConnection();
            PreparedStatement statement = connection.prepareStatement(sql)
        ) {

            statement.setString(1, username);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {

                    User user = new User(
                        resultSet.getInt("user_id"),
                        resultSet.getString("username"),
                        resultSet.getString("password_hash"),
                        resultSet.getBoolean("is_active"),
                        resultSet.getString("role")
                    );

                    return Optional.of(user);
                }
            }
        }

        return Optional.empty();
    }
}