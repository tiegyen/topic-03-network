
package com.course.registration.client;

import com.course.registration.client.service.StudentService;
import com.course.registration.common.protocol.Response;

public class StudentClientTest {

    public static void main(String[] args) {

        StudentService client = new StudentService();

        try {

            client.connect();

            // 1. LOGIN
            Response login = client.login(
                    "student01",
                    "student123"
            );

            System.out.println("LOGIN: " + login.getMessage());

            if (!login.isSuccess()) {
                return;
            }

            // 2. GET COURSES
            Response courses = client.getCourses();

            System.out.println(
                    "COURSES: " + courses.getMessage()
            );

            // 3. GET COURSE SECTIONS
            Response sections = client.getCourseSections(1);

            System.out.println(
                    "SECTIONS: " + sections.getMessage()
            );

            // 4. GET REGISTRATIONS
            Response registrations = client.getRegistrations();

            System.out.println(
                    "REGISTRATIONS: " + registrations.getMessage()
            );

            System.out.println(
                    registrations.getData()
            );

        } catch (Exception e) {

            e.printStackTrace();

        } finally {

            client.disconnect();
        }
    }
}
