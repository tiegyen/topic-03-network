package com.course.registration.server.service;

import java.sql.SQLException;
import java.util.List;

import com.course.registration.common.model.Course;

public class CourseServiceTest {

    public static void main(String[] args) {

        CourseService courseService = new CourseService();

        try {
            List<Course> courses = courseService.getAllCourses();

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