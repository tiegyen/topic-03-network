package com.course.registration.common.model;

import java.time.LocalDateTime;

public class Registration {

    private int registrationId;
    private String status;
    private LocalDateTime registeredAt;
    private int sectionId;
    private int studentId;

    public Registration() {
    }

    public Registration(
            int registrationId,
            String status,
            LocalDateTime registeredAt,
            int sectionId,
            int studentId
    ) {
        this.registrationId = registrationId;
        this.status = status;
        this.registeredAt = registeredAt;
        this.sectionId = sectionId;
        this.studentId = studentId;
    }

    public int getRegistrationId() {
        return registrationId;
    }

    public void setRegistrationId(int registrationId) {
        this.registrationId = registrationId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getRegisteredAt() {
        return registeredAt;
    }

    public void setRegisteredAt(LocalDateTime registeredAt) {
        this.registeredAt = registeredAt;
    }

    public int getSectionId() {
        return sectionId;
    }

    public void setSectionId(int sectionId) {
        this.sectionId = sectionId;
    }

    public int getStudentId() {
        return studentId;
    }

    public void setStudentId(int studentId) {
        this.studentId = studentId;
    }
}