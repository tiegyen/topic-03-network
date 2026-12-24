package com.course.registration.server.security;

import java.security.GeneralSecurityException;

public class PasswordUtilTest {


	public static void main(String[] args) {
        try {
            String password = "123456";

            String hashedPassword =
                    PasswordUtil.hashPassword(password);

            boolean correctPassword =
                    PasswordUtil.verifyPassword(
                            "123456", hashedPassword);

            boolean incorrectPassword =
                    PasswordUtil.verifyPassword(
                            "abcdef", hashedPassword);

            System.out.println("Correct password: " + correctPassword);
            System.out.println("Incorrect password: " + incorrectPassword);

        } catch (GeneralSecurityException e) {
            e.printStackTrace();
        }
    }
}