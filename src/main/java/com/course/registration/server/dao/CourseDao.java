package com.course.registration.server.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import com.course.registration.common.model.Course;
import com.course.registration.server.database.DatabaseConnection;

public class CourseDao {

    public List<Course> getAllCourses() throws SQLException {

        List<Course> courses = new ArrayList<>();

        String sql = """
                SELECT course_id, course_code, credits, course_name
                FROM courses
                """;

        try (
            Connection connection = DatabaseConnection.getConnection();
            PreparedStatement statement = connection.prepareStatement(sql);
            ResultSet resultSet = statement.executeQuery()
        ) {

            while (resultSet.next()) {

                Course course = new Course(
                    resultSet.getInt("course_id"),
                    resultSet.getString("course_code"),
                    resultSet.getInt("credits"),
                    resultSet.getString("course_name")
                );

                courses.add(course);
            }
        }

        return courses;
    }
}