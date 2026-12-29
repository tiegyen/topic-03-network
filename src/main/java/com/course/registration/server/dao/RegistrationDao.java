package com.course.registration.server.dao;

import com.course.registration.common.model.CourseSection;
import com.course.registration.common.model.RegistrationInfo;
import java.util.ArrayList;
import java.util.List;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

public class RegistrationDao {

    public List<Map<String, Object>> getRegistrationsBySectionId(
            Connection connection, int sectionId) throws SQLException {

        List<Map<String, Object>> registrations = new ArrayList<>();

        String sql = """
                SELECT
                    r.registration_id,
                    s.student_id,
                    s.full_name,
                    r.status,
                    r.registered_at
                FROM registrations r
                JOIN students s
                    ON r.student_id = s.student_id
                WHERE r.section_id = ?
                  AND r.status = 'REGISTERED'
                ORDER BY r.registered_at DESC
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, sectionId);

            try (ResultSet rs = statement.executeQuery()) {

                while (rs.next()) {

                    Map<String, Object> registration = new LinkedHashMap<>();

                    registration.put("registrationId",
                            rs.getInt("registration_id"));

                    registration.put("studentId",
                            rs.getInt("student_id"));

                    registration.put("studentName",
                            rs.getString("full_name"));

                    registration.put("status",
                            rs.getString("status"));

                    registration.put("registeredAt",
                            rs.getTimestamp("registered_at").toString());

                    registrations.add(registration);
                }
            }
        }

        return registrations;
    }

    public CourseSection getSectionForUpdate(
            Connection connection, int sectionId) throws SQLException {

        String sql = """
                SELECT section_id, section_code, semester,
                       academic_year, max_capacity, status, course_id
                FROM course_sections
                WHERE section_id = ?
                FOR UPDATE
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, sectionId);

            try (ResultSet rs = statement.executeQuery()) {

                if (rs.next()) {
                    return new CourseSection(
                            rs.getInt("section_id"),
                            rs.getString("section_code"),
                            rs.getString("semester"),
                            rs.getString("academic_year"),
                            rs.getInt("max_capacity"),
                            rs.getString("status"),
                            rs.getInt("course_id"));
                }

                return null;
            }
        }
    }

    public int countRegisteredStudents(
            Connection connection, int sectionId) throws SQLException {

        String sql = """
                SELECT COUNT(*)
                FROM registrations
                WHERE section_id = ?
                AND status = 'REGISTERED'
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, sectionId);

            try (ResultSet rs = statement.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    public boolean hasRegistered(
            Connection connection, int studentId, int sectionId)
            throws SQLException {

        String sql = """
                SELECT registration_id
                FROM registrations
                WHERE student_id = ?
                AND section_id = ?
                AND status = 'REGISTERED'
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, studentId);
            statement.setInt(2, sectionId);

            try (ResultSet rs = statement.executeQuery()) {
                return rs.next();
            }
        }
    }

    public boolean hasCompletedPrerequisites(
            Connection connection, int studentId, int courseId)
            throws SQLException {

        String sql = """
                SELECT COUNT(*)
                FROM prerequisites p
                WHERE p.course_id = ?
                AND NOT EXISTS (
                    SELECT 1
                    FROM registrations r
                    JOIN course_sections cs
                        ON r.section_id = cs.section_id
                    WHERE r.student_id = ?
                    AND cs.course_id = p.prerequisite_course_id
                    AND r.status = 'COMPLETED'
                )
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, courseId);
            statement.setInt(2, studentId);

            try (ResultSet rs = statement.executeQuery()) {
                rs.next();
                return rs.getInt(1) == 0;
            }
        }
    }

    public boolean registerSection(
            Connection connection, int studentId, int sectionId)
            throws SQLException {

        String checkSql = """
                SELECT registration_id, status
                FROM registrations
                WHERE student_id = ?
                AND section_id = ?
                FOR UPDATE
                """;

        try (PreparedStatement statement = connection.prepareStatement(checkSql)) {

            statement.setInt(1, studentId);
            statement.setInt(2, sectionId);

            try (ResultSet rs = statement.executeQuery()) {

                if (rs.next()) {

                    int registrationId = rs.getInt("registration_id");
                    String status = rs.getString("status");

                    if ("REGISTERED".equals(status)) {
                        return false;
                    }

                    if ("COMPLETED".equals(status)) {
                        return false;
                    }

                    if ("CANCELLED".equals(status)) {

                        String updateSql = """
                                UPDATE registrations
                                SET status = 'REGISTERED',
                                    registered_at = CURRENT_TIMESTAMP
                                WHERE registration_id = ?
                                AND status = 'CANCELLED'
                                """;

                        try (PreparedStatement updateStatement = connection.prepareStatement(updateSql)) {

                            updateStatement.setInt(1, registrationId);

                            return updateStatement.executeUpdate() > 0;
                        }
                    }
                }
            }
        }

        String insertSql = """
                INSERT INTO registrations
                    (student_id, section_id, status)
                VALUES (?, ?, 'REGISTERED')
                """;

        try (PreparedStatement statement = connection.prepareStatement(insertSql)) {

            statement.setInt(1, studentId);
            statement.setInt(2, sectionId);

            return statement.executeUpdate() > 0;
        }
    }

    public boolean cancelRegistration(
            Connection connection, int studentId, int sectionId)
            throws SQLException {

        String sql = """
                UPDATE registrations
                SET status = 'CANCELLED'
                WHERE student_id = ?
                AND section_id = ?
                AND status = 'REGISTERED'
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, studentId);
            statement.setInt(2, sectionId);

            return statement.executeUpdate() > 0;
        }
    }

    public List<RegistrationInfo> getRegistrationsByStudentId(
            Connection connection, int studentId) throws SQLException {

        List<RegistrationInfo> registrations = new ArrayList<>();

        String sql = """
                SELECT
                    r.registration_id,
                    r.section_id,
                    c.course_code,
                    c.course_name,
                    cs.section_code,
                    cs.semester,
                    cs.academic_year,
                    r.status
                FROM registrations r
                JOIN course_sections cs
                    ON r.section_id = cs.section_id
                JOIN courses c
                    ON cs.course_id = c.course_id
                WHERE r.student_id = ?
                AND r.status = 'REGISTERED'
                ORDER BY r.registered_at DESC
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, studentId);

            try (ResultSet rs = statement.executeQuery()) {

                while (rs.next()) {

                    RegistrationInfo registration = new RegistrationInfo(
                            rs.getInt("registration_id"),
                            rs.getInt("section_id"),
                            rs.getString("course_code"),
                            rs.getString("course_name"),
                            rs.getString("section_code"),
                            rs.getString("semester"),
                            rs.getString("academic_year"),
                            rs.getString("status"));

                    registrations.add(registration);
                }
            }
        }

        return registrations;
    }
    
    public boolean completeRegistration(
            Connection connection, int studentId, int sectionId)
            throws SQLException {

        String sql = """
                UPDATE registrations
                SET status = 'COMPLETED'
                WHERE student_id = ?
                AND section_id = ?
                AND status = 'REGISTERED'
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, studentId);
            statement.setInt(2, sectionId);

            return statement.executeUpdate() > 0;
        }
    }

}