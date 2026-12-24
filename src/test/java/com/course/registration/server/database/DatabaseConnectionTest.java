package com.course.registration.server.database;
// import java.sql.Connection;
// import java.sql.PreparedStatement;
// import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

import com.course.registration.common.model.Course;
import com.course.registration.server.dao.CourseDao;

public class DatabaseConnectionTest {
    
    // public static void main(String[] args) throws SQLException
    // {
    //     try (Connection connection = DatabaseConnection.getConnection())
    //     {
    //         if (connection != null)
    //         {
    //             System.out.println("Database connection successfully");
    //         }
    //     }
    //     catch (SQLException e)
    //     {
    //         e.printStackTrace();
    //     }
    // }

	// test 2
	
    // public static void main(String[] args) 
    // {
    //     String sql = "SELECT course_id, course_code, course_name FROM courses";

    //     try (
    //         Connection connection = DatabaseConnection.getConnection();
    //         PreparedStatement statement = connection.prepareStatement(sql);
    //         ResultSet resultSet = statement.executeQuery()
    //     )
    //     {
    //         System.out.println("Courses:");
    //         while (resultSet.next())
    //         {
    //             int courseId = resultSet.getInt("course_id");
    //             String courseCode = resultSet.getString("course_code");
    //             String courseName = resultSet.getString("course_name");

    //             System.out.println(courseId + " - " + courseCode + " - " + courseName);
    //         }
    //     }
    //     catch (SQLException e)
    //     {
    //         e.printStackTrace();
    //     }

    // }

	//test 3
	
    public static void main(String[] args) {

        CourseDao courseDao = new CourseDao();

        try {
            List<Course> courses = courseDao.getAllCourses();

            for (Course course : courses) {
                System.out.println(
                    course.getCourseId() + " | " +
                    course.getCourseCode() + " | " +
                    course.getCredits() + " | " +
                    course.getCourseName()
                );
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }


}
