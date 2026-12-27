package com.course.registration.server.dao;

import com.course.registration.common.model.CourseSection;
import com.course.registration.server.database.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class CourseSectionDao {

    public List<CourseSection> getSectionsByCourseId(int courseId) throws SQLException {
        List<CourseSection> sections = new ArrayList<>();

        String sql = """
                SELECT section_id, section_code, semester,
                       academic_year, max_capacity, status, course_id
                FROM course_sections
                WHERE course_id = ?
                ORDER BY section_id
                """;

        try (
            Connection connection = DatabaseConnection.getConnection();
            PreparedStatement statement = connection.prepareStatement(sql)
        ) {
            statement.setInt(1, courseId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    CourseSection section = new CourseSection(
                            resultSet.getInt("section_id"),
                            resultSet.getString("section_code"),
                            resultSet.getString("semester"),
                            resultSet.getString("academic_year"),
                            resultSet.getInt("max_capacity"),
                            resultSet.getString("status"),
                            resultSet.getInt("course_id")
                    );
                    sections.add(section);
                }
            }
        }

        return sections;
    }

    public boolean updateSectionStatus(int sectionId, String status) throws SQLException {
        String sql = "UPDATE course_sections SET status = ? WHERE section_id = ?";

        try (
            Connection connection = DatabaseConnection.getConnection();
            PreparedStatement statement = connection.prepareStatement(sql)
        ) {
            statement.setString(1, status);
            statement.setInt(2, sectionId);
            return statement.executeUpdate() > 0;
        }
    }

    public boolean updateMaxCapacity(int sectionId, int newCapacity) throws SQLException {
        String sql = "UPDATE course_sections SET max_capacity = ? WHERE section_id = ?";

        try (
            Connection connection = DatabaseConnection.getConnection();
            PreparedStatement statement = connection.prepareStatement(sql)
        ) {
            statement.setInt(1, newCapacity);
            statement.setInt(2, sectionId);
            return statement.executeUpdate() > 0;
        }
    }

    /**
     * Tra ve mang 2 phan tu: [sectionCode, courseName] de gui thong bao UDP.
     */
    public String[] getSectionNotificationInfo(int sectionId) throws SQLException {
        String sql = """
                SELECT cs.section_code, c.course_name
                FROM course_sections cs
                JOIN courses c ON cs.course_id = c.course_id
                WHERE cs.section_id = ?
                """;

        try (
            Connection connection = DatabaseConnection.getConnection();
            PreparedStatement statement = connection.prepareStatement(sql)
        ) {
            statement.setInt(1, sectionId);
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return new String[] {
                        rs.getString("section_code"),
                        rs.getString("course_name")
                    };
                }
            }
        }
        return null;
    }
}