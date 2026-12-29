package com.course.registration.server.service;

import com.course.registration.common.model.CourseSection;
import com.course.registration.server.dao.RegistrationDao;
import com.course.registration.server.database.DatabaseConnection;
import com.course.registration.common.model.RegistrationInfo;
import java.util.List;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Map;

public class RegistrationService {

    private final RegistrationDao registrationDao = new RegistrationDao();

    public String registerSection(int studentId, int sectionId)
            throws SQLException {

        if (studentId <= 0 || sectionId <= 0) {
            return "Invalid student ID or section ID";
        }

        try (Connection connection = DatabaseConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {

                CourseSection section = registrationDao.getSectionForUpdate(connection, sectionId);

                if (section == null) {
                    connection.rollback();
                    return "Course section does not exist";
                }

                if (!"OPEN".equals(section.getStatus())) {
                    connection.rollback();
                    return "Course section is closed";
                }

                int registeredCount = registrationDao.countRegisteredStudents(connection, sectionId);

                if (registeredCount >= section.getMaxCapacity()) {
                    connection.rollback();
                    return "Course section is full";
                }

                if (registrationDao.hasRegistered(
                        connection, studentId, sectionId)) {

                    connection.rollback();
                    return "Student has already registered for this section";
                }

                if (!registrationDao.hasCompletedPrerequisites(
                        connection, studentId, section.getCourseId())) {

                    connection.rollback();
                    return "Prerequisite courses have not been completed";
                }

                boolean registered = registrationDao.registerSection(
                        connection, studentId, sectionId);

                if (!registered) {
                    connection.rollback();
                    return "Registration failed";
                }

                connection.commit();

                return "Registration successfully";

            } catch (SQLException | RuntimeException e) {

                connection.rollback();
                throw e;
            }
        }
    }

    public String cancelRegistration(int studentId, int sectionId)
            throws SQLException {

        if (studentId <= 0 || sectionId <= 0) {
            return "Invalid student ID or section ID";
        }

        try (Connection connection = DatabaseConnection.getConnection()) {

            boolean cancelled = registrationDao.cancelRegistration(
                    connection, studentId, sectionId);

            if (!cancelled) {
                return "Registration not found or already cancelled";
            }

            return "Cancellation successfully";
        }
    }

    public List<RegistrationInfo> getRegistrationsByStudentId(
            int studentId) throws SQLException {

        if (studentId <= 0) {
            throw new IllegalArgumentException("Invalid student ID");
        }

        try (Connection connection = DatabaseConnection.getConnection()) {

            return registrationDao.getRegistrationsByStudentId(
                    connection, studentId);
        }
    }

    public List<Map<String, Object>> getRegistrationsBySectionId(
            int sectionId) throws SQLException {

        if (sectionId <= 0) {
            throw new IllegalArgumentException("Invalid section ID");
        }

        try (Connection connection = DatabaseConnection.getConnection()) {

            return registrationDao.getRegistrationsBySectionId(
                    connection, sectionId);
        }
    }
    
    public String completeRegistration(int studentId, int sectionId)
            throws SQLException {

        if (studentId <= 0 || sectionId <= 0) {
            return "Invalid student ID or section ID";
        }

        try (Connection connection = DatabaseConnection.getConnection()) {

            boolean completed = registrationDao.completeRegistration(
                    connection, studentId, sectionId
            );

            if (!completed) {
                return "Registration not found or cannot be completed";
            }

            return "Course completed successfully";
        }
    }

}