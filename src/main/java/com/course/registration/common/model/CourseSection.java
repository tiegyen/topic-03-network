package com.course.registration.common.model;

public class CourseSection {

    private int sectionId;
    private String sectionCode;
    private String semester;
    private String academicYear;
    private int maxCapacity;
    private String status;
    private int courseId;

    public CourseSection() {
    }

    public CourseSection(
            int sectionId,
            String sectionCode,
            String semester,
            String academicYear,
            int maxCapacity,
            String status,
            int courseId
    ) {
        this.sectionId = sectionId;
        this.sectionCode = sectionCode;
        this.semester = semester;
        this.academicYear = academicYear;
        this.maxCapacity = maxCapacity;
        this.status = status;
        this.courseId = courseId;
    }

    public int getSectionId() {
        return sectionId;
    }

    public void setSectionId(int sectionId) {
        this.sectionId = sectionId;
    }

    public String getSectionCode() {
        return sectionCode;
    }

    public void setSectionCode(String sectionCode) {
        this.sectionCode = sectionCode;
    }

    public String getSemester() {
        return semester;
    }

    public void setSemester(String semester) {
        this.semester = semester;
    }

    public String getAcademicYear() {
        return academicYear;
    }

    public void setAcademicYear(String academicYear) {
        this.academicYear = academicYear;
    }

    public int getMaxCapacity() {
        return maxCapacity;
    }

    public void setMaxCapacity(int maxCapacity) {
        this.maxCapacity = maxCapacity;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public int getCourseId() {
        return courseId;
    }

    public void setCourseId(int courseId) {
        this.courseId = courseId;
    }
}