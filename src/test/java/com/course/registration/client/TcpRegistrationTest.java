
package com.course.registration.client;

import com.course.registration.common.protocol.Request;
import com.course.registration.common.protocol.Response;
import com.course.registration.common.protocol.MessageType;

import com.google.gson.Gson;
import com.google.gson.JsonObject;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

public class TcpRegistrationTest {

    private static final String HOST = "localhost";
    private static final int PORT = 5000;

    private static final Gson gson = new Gson();

    public static void main(String[] args) {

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

            // 1. Login
            JsonObject loginData = new JsonObject();
            loginData.addProperty("username", "student01");
            loginData.addProperty("password", "student123");

            Request loginRequest = new Request(
                    MessageType.LOGIN,
                    loginData
            );

            sendRequest(writer, loginRequest, reader);

            // 2. Register section
            JsonObject registrationData = new JsonObject();
            registrationData.addProperty("sectionId", 2);

            Request registrationRequest = new Request(
                    MessageType.REGISTER_SECTION,
                    registrationData
            );

            sendRequest(writer, registrationRequest, reader);

        } catch (IOException e) {

            e.printStackTrace();
        }
    }

    private static void sendRequest(
            PrintWriter writer,
            Request request,
            BufferedReader reader
    ) throws IOException {

        writer.println(gson.toJson(request));

        String responseLine = reader.readLine();

        if (responseLine == null) {
            System.out.println("Server disconnected.");
            return;
        }

        Response response = gson.fromJson(
                responseLine,
                Response.class
        );

        System.out.println("--------------------------------");
        System.out.println("Success: " + response.isSuccess());
        System.out.println("Message: " + response.getMessage());
        System.out.println("Data: " + response.getData());
    }
}
