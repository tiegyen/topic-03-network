package com.course.registration.server.service;

import java.security.GeneralSecurityException;
import java.sql.SQLException;
import java.util.Optional;

import com.course.registration.common.model.User;
import com.course.registration.server.dao.UserDao;
import com.course.registration.server.security.PasswordUtil;

public class AuthService {

    private UserDao userDao = new UserDao();

    public Optional<User> login(String username, String password)
            throws SQLException, GeneralSecurityException {

        Optional<User> result = userDao.findByUsername(username);

        if (result.isEmpty()) {
            return Optional.empty();
        }

        User user = result.get();

        if (!user.isActive()) {
            return Optional.empty();
        }

        boolean passwordValid = PasswordUtil.verifyPassword(
                password,
                user.getPasswordHash()
        );

        if (!passwordValid) {
            return Optional.empty();
        }

        return Optional.of(user);
    }
}