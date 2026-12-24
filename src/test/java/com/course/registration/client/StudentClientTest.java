
package com.course.registration.client;

import com.course.registration.client.service.StudentClient;
import com.course.registration.common.protocol.Response;

public class StudentClientTest {

    public static void main(String[] args) {

        StudentClient client = new StudentClient();

        try {

            client.connect();

            Response login = client.login(
                    "student01",
                    "student123"
            );

            System.out.println("LOGIN: " + login.getMessage());

            if (!login.isSuccess()) {
                return;
            }

            Response courses = client.getCourses();
            System.out.println("COURSES: " + courses.getMessage());

            Response sections = client.getCourseSections(1);
            System.out.println("SECTIONS: " + sections.getMessage());

        } catch (Exception e) {

            e.printStackTrace();

        } finally {

            client.disconnect();
        }
    }
}
