package com.course.registration.common.model;

public class Course {

    private int courseId;
    private String courseCode;
    private int credits;
    private String courseName;
    private String prerequisiteCourses;

    public Course() {
    }

    public Course(int courseId, String courseCode, int credits, String courseName, String prerequisiteCourses) {
        this.courseId = courseId;
        this.courseCode = courseCode;
        this.credits = credits;
        this.courseName = courseName;
        this.prerequisiteCourses = prerequisiteCourses;
    }

    public int getCourseId() {
        return courseId;
    }

    public void setCourseId(int courseId) {
        this.courseId = courseId;
    }

    public String getCourseCode() {
        return courseCode;
    }

    public void setCourseCode(String courseCode) {
        this.courseCode = courseCode;
    }

    public int getCredits() {
        return credits;
    }

    public void setCredits(int credits) {
        this.credits = credits;
    }

    public String getCourseName() {
        return courseName;
    }

    public void setCourseName(String courseName) {
        this.courseName = courseName;
    }
    
    public String getPrerequisiteCourses() {
        return prerequisiteCourses;
    }

    public void setPrerequisiteCourses(String prerequisiteCourses) {
        this.prerequisiteCourses = prerequisiteCourses;
    }
}
