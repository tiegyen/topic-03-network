package com.course.registration.client.test;

import com.course.registration.common.protocol.MessageType;
import com.course.registration.common.protocol.Request;
import com.course.registration.common.protocol.Response;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

public class TcpClientTest {

    private static final String HOST = "localhost";
    private static final int PORT = 5000;

    public static void main(String[] args) {

        Gson gson = new Gson();

        try (
                Socket socket = new Socket(HOST, PORT);

                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(
                                socket.getInputStream(),
                                StandardCharsets.UTF_8
                        )
                );

                PrintWriter writer = new PrintWriter(
                        new OutputStreamWriter(
                                socket.getOutputStream(),
                                StandardCharsets.UTF_8
                        ),
                        true
                )
        ) {

            System.out.println("Connected to TCP Server!");

          
            // 1. LOGIN REQUEST
           

            JsonObject loginData = new JsonObject();

            loginData.addProperty("username", "student01");
            loginData.addProperty("password", "student123");

            Request loginRequest = new Request(
                    MessageType.LOGIN,
                    loginData
            );

            String loginJson = gson.toJson(loginRequest);

            System.out.println("\nSending LOGIN request:");
            System.out.println(loginJson);

            writer.println(loginJson);

            String loginResponseJson = reader.readLine();

            Response loginResponse = gson.fromJson(
                    loginResponseJson,
                    Response.class
            );

            System.out.println("\nLOGIN response:");
            System.out.println(gson.toJson(loginResponse));

          
            // 2. GET COURSES REQUEST
         

            if (loginResponse.isSuccess()) {

                Request courseRequest = new Request(
                        MessageType.GET_COURSES,
                        new JsonObject()
                );

                String courseJson = gson.toJson(courseRequest);

                System.out.println("\nSending GET_COURSES request:");
                System.out.println(courseJson);

                writer.println(courseJson);

                String courseResponseJson = reader.readLine();

                Response courseResponse = gson.fromJson(
                        courseResponseJson,
                        Response.class
                );

                System.out.println("\nGET_COURSES response:");
                System.out.println(gson.toJson(courseResponse));
                
             // 3. GET COURSE SECTIONS REQUEST
                JsonObject sectionData = new JsonObject();
                sectionData.addProperty("courseId", 1);

                Request sectionRequest = new Request(
                        MessageType.GET_COURSE_SECTIONS,
                        sectionData
                );

                String sectionJson = gson.toJson(sectionRequest);

                System.out.println("\nSending GET_COURSE_SECTIONS request:");
                System.out.println(sectionJson);

                writer.println(sectionJson);

                String sectionResponseJson = reader.readLine();

                Response sectionResponse = gson.fromJson(
                        sectionResponseJson,
                        Response.class
                );

                System.out.println("\nGET_COURSE_SECTIONS response:");
                System.out.println(gson.toJson(sectionResponse));

            } else {

                System.out.println(
                        "\nLogin failed. Cannot retrieve courses."
                );
            }
            
        } catch (IOException e) {

            System.err.println(
                    "TCP Client error: " + e.getMessage()
            );
        }
    }
}