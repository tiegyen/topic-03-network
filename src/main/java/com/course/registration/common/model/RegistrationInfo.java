
package com.course.registration.common.model;

public class RegistrationInfo {

    private int registrationId;
    private int sectionId;
    private String courseCode;
    private String courseName;
    private String sectionCode;
    private String semester;
    private String academicYear;
    private String status;

    public RegistrationInfo() {
    }

    public RegistrationInfo(
            int registrationId,
            int sectionId,
            String courseCode,
            String courseName,
            String sectionCode,
            String semester,
            String academicYear,
            String status) {

        this.registrationId = registrationId;
        this.sectionId = sectionId;
        this.courseCode = courseCode;
        this.courseName = courseName;
        this.sectionCode = sectionCode;
        this.semester = semester;
        this.academicYear = academicYear;
        this.status = status;
    }

    public int getRegistrationId() {
        return registrationId;
    }

    public int getSectionId() {
        return sectionId;
    }

    public String getCourseCode() {
        return courseCode;
    }

    public String getCourseName() {
        return courseName;
    }

    public String getSectionCode() {
        return sectionCode;
    }

    public String getSemester() {
        return semester;
    }

    public String getAcademicYear() {
        return academicYear;
    }

    public String getStatus() {
        return status;
    }
}
