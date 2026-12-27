package com.course.registration.server.service;

import java.sql.SQLException;
import java.util.List;

import com.course.registration.common.model.Course;
import com.course.registration.common.model.CourseSection;
import com.course.registration.server.dao.CourseDao;
import com.course.registration.server.dao.CourseSectionDao;

public class CourseService {

    private final CourseDao courseDao = new CourseDao();
    private final CourseSectionDao courseSectionDao = new CourseSectionDao();

    public List<Course> getAllCourses() throws SQLException {
        return courseDao.getAllCourses();
    }

    public List<CourseSection> getSectionsByCourseId(int courseId) throws SQLException {
        if (courseId <= 0) {
            throw new IllegalArgumentException("Invalid Course ID");
        }
        return courseSectionDao.getSectionsByCourseId(courseId);
    }

    public boolean openSection(int sectionId) throws SQLException {
        if (sectionId <= 0) {
            throw new IllegalArgumentException("Invalid Section ID");
        }
        return courseSectionDao.updateSectionStatus(sectionId, "OPEN");
    }

    public boolean closeSection(int sectionId) throws SQLException {
        if (sectionId <= 0) {
            throw new IllegalArgumentException("Invalid Section ID");
        }
        return courseSectionDao.updateSectionStatus(sectionId, "CLOSED");
    }

    public boolean updateCapacity(int sectionId, int newCapacity) throws SQLException {
        if (sectionId <= 0 || newCapacity <= 0) {
            throw new IllegalArgumentException("Invalid sectionId or capacity");
        }
        return courseSectionDao.updateMaxCapacity(sectionId, newCapacity);
    }

    public String[] getSectionNotificationInfo(int sectionId) throws SQLException {
        return courseSectionDao.getSectionNotificationInfo(sectionId);
    }
}