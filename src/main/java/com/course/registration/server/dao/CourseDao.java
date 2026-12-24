package com.course.registration.server.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import com.course.registration.common.model.Course;
import com.course.registration.server.database.DatabaseConnection;
import com.course.registration.common.model.RegistrationInfo;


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
	
	    try (PreparedStatement statement =
	            connection.prepareStatement(sql)) {
	
	        statement.setInt(1, studentId);
	
	        try (ResultSet rs = statement.executeQuery()) {
	
	            while (rs.next()) {
	
	                RegistrationInfo registration =
	                        new RegistrationInfo(
	                                rs.getInt("registration_id"),
	                                rs.getInt("section_id"),
	                                rs.getString("course_code"),
	                                rs.getString("course_name"),
	                                rs.getString("section_code"),
	                                rs.getString("semester"),
	                                rs.getString("academic_year"),
	                                rs.getString("status")
	                        );
	
	                registrations.add(registration);
	            }
	        }
	    }
	
	    return registrations;
	}

    
    
    
}