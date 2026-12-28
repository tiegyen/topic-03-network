
package com.course.registration.common.protocol;

public class UdpMessage {

    private String type;

    private int userId;
    private String username;

    private int sectionId;
    private String sectionCode;
    private String courseName;

    public UdpMessage() {
    }

    public UdpMessage(
            String type,
            int userId,
            String username,
            int sectionId,
            String sectionCode,
            String courseName) {

        this.type = type;
        this.userId = userId;
        this.username = username;
        this.sectionId = sectionId;
        this.sectionCode = sectionCode;
        this.courseName = courseName;
    }

    public String getType() {
        return type;
    }

    public int getUserId() {
        return userId;
    }

    public String getUsername() {
        return username;
    }

    public int getSectionId() {
        return sectionId;
    }

    public String getSectionCode() {
        return sectionCode;
    }

    public String getCourseName() {
        return courseName;
    }

    public void setType(String type) {
        this.type = type;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public void setSectionId(int sectionId) {
        this.sectionId = sectionId;
    }

    public void setSectionCode(String sectionCode) {
        this.sectionCode = sectionCode;
    }

    public void setCourseName(String courseName) {
        this.courseName = courseName;
    }
}
