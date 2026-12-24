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

    public List<CourseSection> getSectionsByCourseId(int courseId)
            throws SQLException {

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

                PreparedStatement statement =
                        connection.prepareStatement(sql)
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
}