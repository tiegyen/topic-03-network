
package com.course.registration.client;

import com.course.registration.common.protocol.MessageType;
import com.course.registration.common.protocol.Request;
import com.course.registration.common.protocol.Response;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class TcpConcurrentClientTest {

    private static final String HOST = "localhost";
    private static final int PORT = 5000;
    private static final int CLIENT_COUNT = 5;

    private static final Gson gson = new Gson();

    public static void main(String[] args) {

        ExecutorService clientPool =
                Executors.newFixedThreadPool(CLIENT_COUNT);

        for (int i = 1; i <= CLIENT_COUNT; i++) {

            final int clientId = i;

            clientPool.execute(() -> {
                runClient(clientId);
            });
        }

        clientPool.shutdown();
    }

    private static void runClient(int clientId) {

        System.out.println("Client " + clientId + " connecting...");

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

            // Login
            JsonObject loginData = new JsonObject();
            loginData.addProperty("username", "student01");
            loginData.addProperty("password", "student123");

            Request loginRequest = new Request(
                    MessageType.LOGIN,
                    loginData
            );

            sendRequest(writer, reader, loginRequest, clientId);

            // Get courses
            Request coursesRequest = new Request(
                    MessageType.GET_COURSES,
                    new JsonObject()
            );

            sendRequest(writer, reader, coursesRequest, clientId);

        } catch (IOException e) {

            System.err.println(
                    "Client " + clientId + " error: " + e.getMessage()
            );
        }
    }

    private static void sendRequest(
            PrintWriter writer,
            BufferedReader reader,
            Request request,
            int clientId
    ) throws IOException {

        writer.println(gson.toJson(request));

        String responseLine = reader.readLine();

        if (responseLine == null) {
            System.out.println(
                    "Client " + clientId + ": Server disconnected"
            );
            return;
        }

        Response response = gson.fromJson(
                responseLine,
                Response.class
        );

        System.out.println(
                "Client " + clientId
                + " | Success: " + response.isSuccess()
                + " | Message: " + response.getMessage()
        );
    }
}
