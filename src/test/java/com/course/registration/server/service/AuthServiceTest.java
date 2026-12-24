package com.course.registration.server.service;

import java.sql.SQLException;
import java.security.GeneralSecurityException;
import java.util.Optional;

import com.course.registration.common.model.User;

public class AuthServiceTest {

    public static void main(String[] args) {

        AuthService authService = new AuthService();

        try {
            // Test 1: Correct credentials
            Optional<User> result1 =
                    authService.login("student01", "student123");

            System.out.println(
                    "Correct credentials: " + result1.isPresent()
            );

            // Test 2: Incorrect password
            Optional<User> result2 =
                    authService.login("student01", "wrongpassword");

            System.out.println(
                    "Incorrect password: " + result2.isPresent()
            );

            // Test 3: Unknown username
            Optional<User> result3 =
                    authService.login("unknown", "123456");

            System.out.println(
                    "Unknown username: " + result3.isPresent()
            );

        } catch (SQLException | GeneralSecurityException e) {
            e.printStackTrace();
        }
    }
}