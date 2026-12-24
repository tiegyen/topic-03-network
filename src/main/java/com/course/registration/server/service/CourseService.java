package com.course.registration.server.service;

import java.sql.SQLException;
import java.util.List;

import com.course.registration.common.model.Course;
import com.course.registration.server.dao.CourseDao;

public class CourseService {

    private CourseDao courseDao = new CourseDao();

    public List<Course> getAllCourses() throws SQLException
    {
        return courseDao.getAllCourses();
    }
}
