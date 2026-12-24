package com.course.registration.common.protocol;

import com.google.gson.Gson;
import com.google.gson.JsonObject;

public class ProtocolTest {

    public static void main(String[] args) {

        Gson gson = new Gson();

        // 1. Create Request
        JsonObject data = new JsonObject();
        data.addProperty("username", "student01");
        data.addProperty("password", "student123");

        Request request = new Request(MessageType.LOGIN, data);

        // 2. Convert Request to JSON
        String jsonRequest = gson.toJson(request);

        System.out.println("Request JSON:");
        System.out.println(jsonRequest);

        // 3. Convert JSON back to Request
        Request receivedRequest = gson.fromJson(jsonRequest, Request.class);

        System.out.println("\nReceived Request:");
        System.out.println("Type: " + receivedRequest.getType());
        System.out.println("Username: "
                + receivedRequest.getData().get("username").getAsString());

        // 4. Create Response
        JsonObject responseData = new JsonObject();
        responseData.addProperty("userId", 2);
        responseData.addProperty("username", "student01");
        responseData.addProperty("role", "STUDENT");

        Response response = new Response(
                true,
                "Login successful",
                responseData
        );

        // 5. Convert Response to JSON
        String jsonResponse = gson.toJson(response);

        System.out.println("\nResponse JSON:");
        System.out.println(jsonResponse);

        // 6. Convert JSON back to Response
        Response receivedResponse = gson.fromJson(jsonResponse, Response.class);

        System.out.println("\nReceived Response:");
        System.out.println("Success: " + receivedResponse.isSuccess());
        System.out.println("Message: " + receivedResponse.getMessage());
        System.out.println("Username: "
                + receivedResponse.getData().getAsJsonObject()
                .get("username").getAsString());
    }
}