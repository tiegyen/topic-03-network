package com.course.registration.server.tcp;

import com.course.registration.common.model.Course;
import com.course.registration.common.model.CourseSection;
import com.course.registration.common.model.RegistrationInfo;
import com.course.registration.common.model.User;
import com.course.registration.common.protocol.Request;
import com.course.registration.common.protocol.Response;

import com.course.registration.server.service.AuthService;
import com.course.registration.server.service.CourseService;
import com.course.registration.server.service.RegistrationService;
import com.course.registration.server.udp.UDPServer;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.sql.SQLException;

public class ClientHandler implements Runnable {

    private final Socket clientConnection;
    private final UDPServer udpNotificationServer;

    private final Gson gson = new Gson();
    private final AuthService authService = new AuthService();
    private final CourseService courseService = new CourseService();
    private final RegistrationService registrationService = new RegistrationService();

    private User authenticatedUser;

    public ClientHandler(Socket clientConnection) {
        this(clientConnection, null);
    }

    public ClientHandler(Socket clientConnection, UDPServer udpNotificationServer) {
        this.clientConnection = clientConnection;
        this.udpNotificationServer = udpNotificationServer;
    }

    @Override
    public void run() {
        try (
                Socket clientSocket = clientConnection;

                BufferedReader clientReader = new BufferedReader(
                        new InputStreamReader(clientSocket.getInputStream(), StandardCharsets.UTF_8));

                PrintWriter clientWriter = new PrintWriter(
                        new OutputStreamWriter(clientSocket.getOutputStream(), StandardCharsets.UTF_8), true)) {

            System.out.println("Handling client: " + clientSocket.getInetAddress());
            String requestJson;
            while ((requestJson = clientReader.readLine()) != null) {
                // System.out.println("--TCP request--");
                // System.out.println("Client: " + clientSocket.getInetAddress());
                // System.out.println("Received JSON: " + requestJson);

                try {

                    Request clientRequest = gson.fromJson(requestJson, Request.class);
                    // System.out.println("Request type: " + (clientRequest != null ?
                    // clientRequest.getType() :
                    // "null"));

                    Response serverResponse = processRequest(clientRequest);
                    String responseJson = gson.toJson(serverResponse);

                    // System.out.println("Response: " + responseJson);
                    clientWriter.println(responseJson);

                } catch (JsonSyntaxException | IllegalArgumentException e) {
                    Response errorResponse = new Response(false, "Invalid request: " + e.getMessage(), null);
                    String errorResponseJson = gson.toJson(errorResponse);
                    System.out.println("Request error: " + e.getMessage());
                    clientWriter.println(errorResponseJson);
                }
            }
        } catch (IOException e) {
            System.err.println("Client connection error: " + e.getMessage());
        } finally {
            System.out.println("Client disconnected: " + clientConnection.getInetAddress());
        }
    }

    private Response processRequest(Request clientRequest) throws IllegalArgumentException {
        if (clientRequest == null || clientRequest.getType() == null) {
            return new Response(false, "Request type is missing", null);
        }
        switch (clientRequest.getType()) {
            case LOGIN:
                return handleLogin(clientRequest);
            case GET_COURSES:
                return handleGetCourses();
            case GET_COURSE_SECTIONS:
                return handleGetCourseSections(clientRequest);
            case REGISTER_SECTION:
                return handleRegisterSection(clientRequest);
            case CANCEL_REGISTRATION:
                return handleCancelRegistration(clientRequest);
            case GET_REGISTRATIONS:
                return handleGetRegistrations();
            case OPEN_SECTION:
                return handleOpenSection(clientRequest);
            case CLOSE_SECTION:
                return handleCloseSection(clientRequest);
            case UPDATE_SECTION_CAPACITY:
                return handleUpdateCapacity(clientRequest);
            case GET_SECTION_REGISTRATIONS:
                return handleGetSectionRegistrations(clientRequest);
            case COMPLETE_REGISTRATION:
                return handleCompleteRegistration(clientRequest);
            default:
                return new Response(false, "This function has not been added yet.", null);
        }
    }

    protected void notifyCourseOpened(int sectionId, String sectionCode, String courseName) {
        if (udpNotificationServer != null) {
            udpNotificationServer.broadcastCourseOpened(sectionId, sectionCode, courseName);
        }
    }

    private Response handleLogin(Request clientRequest) {
        try {
            JsonObject requestData = clientRequest.getData();

            if (requestData == null || !requestData.has("username") || !requestData.has("password")
                    || requestData.get("username").isJsonNull() || requestData.get("password").isJsonNull()) {
                return new Response(false, "Username and password are required", null);
            }

            if (!requestData.get("username").isJsonPrimitive()
                    || !requestData.get("username").getAsJsonPrimitive().isString()
                    || !requestData.get("password").isJsonPrimitive()
                    || !requestData.get("password").getAsJsonPrimitive().isString()) {
                return new Response(false, "Invalid username or password format", null);
            }

            String username = requestData.get("username").getAsString();
            String password = requestData.get("password").getAsString();

            var loginResult = authService.login(username, password);
            if (loginResult.isEmpty()) {
                return new Response(false, "Invalid username or password", null);
            }

            User loggedInUser = loginResult.get();
            this.authenticatedUser = loggedInUser;

            JsonObject userData = new JsonObject();
            userData.addProperty("userId", loggedInUser.getUserId());
            userData.addProperty("username", loggedInUser.getUsername());
            userData.addProperty("role", loggedInUser.getRole());

            return new Response(true, "login successfully", userData);

        } catch (SQLException | GeneralSecurityException e) {
            e.printStackTrace();
            return new Response(false, "Login failed", null);
        }
    }

    private Response handleGetCourses() {
        try {

            var courseList = courseService.getAllCourses();
            JsonArray courseJsonArray = new JsonArray();

            for (Course course : courseList) {
                JsonObject courseData = new JsonObject();

                courseData.addProperty("courseId", course.getCourseId());
                courseData.addProperty("courseCode", course.getCourseCode());
                courseData.addProperty("credits", course.getCredits());
                courseData.addProperty("courseName", course.getCourseName());

                courseJsonArray.add(courseData);
            }

            return new Response(true, "Courses retrieved successfully", courseJsonArray);

        } catch (SQLException e) {
            e.printStackTrace();
            return new Response(false, "unable to retrieve courses", null);
        }
    }

    private Response handleGetCourseSections(Request clientRequest) {
        try {
            JsonObject requestData = clientRequest.getData();
            if (requestData == null || !requestData.has("courseId")
                    || requestData.get("courseId").isJsonNull()
                    || !requestData.get("courseId").isJsonPrimitive()
                    || !requestData.get("courseId").getAsJsonPrimitive().isNumber()) {
                return new Response(false, "Valid courseId is required", null);
            }

            int courseId = requestData.get("courseId").getAsInt();

            var sectionList = courseService.getSectionsByCourseId(courseId);
            JsonArray sectionJsonArray = new JsonArray();

            for (CourseSection section : sectionList) {
                JsonObject sectionData = new JsonObject();
                sectionData.addProperty("sectionId", section.getSectionId());
                sectionData.addProperty("sectionCode", section.getSectionCode());
                sectionData.addProperty("semester", section.getSemester());
                sectionData.addProperty("academicYear", section.getAcademicYear());
                sectionData.addProperty("maxCapacity", section.getMaxCapacity());
                sectionData.addProperty("status", section.getStatus());
                sectionData.addProperty("courseId", section.getCourseId());

                sectionJsonArray.add(sectionData);
            }

            return new Response(true, "Course section retrieved successfully", sectionJsonArray);

        } catch (IllegalArgumentException e) {
            return new Response(false, "Invalid courseId", null);
        } catch (SQLException e) {
            e.printStackTrace();
            return new Response(false, "Unable to retrieve course sections", null);
        }
    }

    private Response handleRegisterSection(Request clientRequest) {

        if (authenticatedUser == null) {
            return new Response(false, "Please login before registering a course section.", null);
        }
        if (!"STUDENT".equals(authenticatedUser.getRole())) {
            return new Response(false, "Only student can register course section.", null);
        }

        try {
            JsonObject requestData = clientRequest.getData();
            if (requestData == null || !requestData.has("sectionId")
                    || requestData.get("sectionId").isJsonNull()
                    || !requestData.get("sectionId").isJsonPrimitive()
                    || !requestData.get("sectionId").getAsJsonPrimitive().isNumber()) {
                return new Response(false, "Valid sectionId is required.", null);
            }

            int sectionId = requestData.get("sectionId").getAsInt();
            if (sectionId <= 0) {
                return new Response(false, "Invalid section ID.", null);
            }

            int studentId = authenticatedUser.getUserId();

            String registrationResult = registrationService.registerSection(
                    studentId,
                    sectionId);

            boolean registrationSuccessful = "Registration successfully".equals(registrationResult);

            if (registrationSuccessful && udpNotificationServer != null) {
                try {
                    String[] sectionNotificationInfo = courseService.getSectionNotificationInfo(sectionId);

                    if (sectionNotificationInfo != null && sectionNotificationInfo.length >= 2) {
                        String sectionCode = sectionNotificationInfo[0] == null ? "" : sectionNotificationInfo[0];
                        String courseName = sectionNotificationInfo[1] == null ? "" : sectionNotificationInfo[1];

                        udpNotificationServer.broadcastStudentRegistered(
                                studentId,
                                authenticatedUser.getUsername(),
                                sectionId,
                                sectionCode,
                                courseName);
                    }

                } catch (SQLException e) {
                    System.err.println(
                            "Registration succeeded, but notification data could not be retrieved: "
                                    + e.getMessage());
                }
            }

            return new Response(registrationSuccessful, registrationResult, null);

        } catch (SQLException e) {
            e.printStackTrace();
            return new Response(false, "Unable to register course section.", null);
        }
    }

    private Response handleCancelRegistration(Request clientRequest) {

        if (authenticatedUser == null) {
            return new Response(false, "Please login before cancelling registration.", null);
        }

        if (!"STUDENT".equals(authenticatedUser.getRole())) {
            return new Response(false, "Only student can cancel registrations.", null);
        }

        try {
            JsonObject requestData = clientRequest.getData();

            if (requestData == null || !requestData.has("sectionId")
                    || requestData.get("sectionId").isJsonNull()
                    || !requestData.get("sectionId").isJsonPrimitive()
                    || !requestData.get("sectionId").getAsJsonPrimitive().isNumber()) {

                return new Response(false, "Valid sectionId is required", null);
            }

            int sectionId = requestData.get("sectionId").getAsInt();

            if (sectionId <= 0) {
                return new Response(false, "Invalid sectionId", null);
            }

            int studentId = authenticatedUser.getUserId();

            String cancellationResult = registrationService.cancelRegistration(
                    studentId,
                    sectionId);

            boolean cancellationSuccessful = "Cancellation successfully".equals(cancellationResult);

            if (cancellationSuccessful) {
                System.out.println("[TCP] Student " + studentId + " cancelled Section " + sectionId);
            }

            if (cancellationSuccessful && udpNotificationServer != null) {
                try {
                    String[] sectionNotificationInfo = courseService.getSectionNotificationInfo(sectionId);

                    if (sectionNotificationInfo != null && sectionNotificationInfo.length >= 2) {
                        udpNotificationServer.broadcastStudentCancelled(
                                studentId,
                                authenticatedUser.getUsername(),
                                sectionId,
                                sectionNotificationInfo[0],
                                sectionNotificationInfo[1]);
                    }

                } catch (SQLException e) {
                    System.err.println(
                            "Cancellation succeeded, but notification data could not be retrieved: "
                                    + e.getMessage());
                }
            }

            return new Response(cancellationSuccessful, cancellationResult, null);

        } catch (SQLException e) {
            e.printStackTrace();
            return new Response(false, "unable to cancel registration.", null);
        }
    }

    private Response handleGetRegistrations() {

        if (authenticatedUser == null) {
            return new Response(false, "Please login first.", null);
        }
        if (!"STUDENT".equals(authenticatedUser.getRole())) {
            return new Response(false, "Only students can view registrations.", null);
        }

        try {
            var registrationList = registrationService.getRegistrationsByStudentId(
                    authenticatedUser.getUserId());

            JsonArray registrationJsonArray = new JsonArray();
            for (RegistrationInfo registration : registrationList) {
                JsonObject registrationData = new JsonObject();
                registrationData.addProperty("registrationId", registration.getRegistrationId());
                registrationData.addProperty("sectionId", registration.getSectionId());
                registrationData.addProperty("courseCode", registration.getCourseCode());
                registrationData.addProperty("courseName", registration.getCourseName());
                registrationData.addProperty("sectionCode", registration.getSectionCode());
                registrationData.addProperty("semester", registration.getSemester());
                registrationData.addProperty("academicYear", registration.getAcademicYear());
                registrationData.addProperty("status", registration.getStatus());

                registrationJsonArray.add(registrationData);
            }

            return new Response(true, "Registrations retrieved successfully", registrationJsonArray);

        } catch (SQLException e) {
            e.printStackTrace();
            return new Response(false, "Unable to retrieve registrations", null);
        }
    }

    private Response handleOpenSection(Request clientRequest) {

        if (authenticatedUser == null || !"MANAGEMENT".equals(authenticatedUser.getRole())) {
            return new Response(false, "Management permission required.", null);
        }

        try {
            JsonObject requestData = clientRequest.getData();
            if (requestData == null || !requestData.has("sectionId")
                    || requestData.get("sectionId").isJsonNull()
                    || !requestData.get("sectionId").isJsonPrimitive()
                    || !requestData.get("sectionId").getAsJsonPrimitive().isNumber()) {
                return new Response(false, "Valid sectionId is required.", null);
            }

            int sectionId = requestData.get("sectionId").getAsInt();
            boolean sectionUpdated = courseService.openSection(sectionId);
            if (!sectionUpdated) {
                return new Response(false, "Section not found.", null);
            }

            String[] sectionNotificationInfo = courseService.getSectionNotificationInfo(sectionId);

            String sectionCode = (sectionNotificationInfo != null
                    && sectionNotificationInfo.length >= 2
                    && sectionNotificationInfo[0] != null)
                            ? sectionNotificationInfo[0]
                            : "";

            String courseName = (sectionNotificationInfo != null
                    && sectionNotificationInfo.length >= 2
                    && sectionNotificationInfo[1] != null)
                            ? sectionNotificationInfo[1]
                            : "";
            notifyCourseOpened(sectionId, sectionCode, courseName);

            return new Response(true, "Section opened successfully.", null);

        } catch (IllegalArgumentException e) {
            return new Response(false, e.getMessage(), null);
        } catch (SQLException e) {
            e.printStackTrace();
            return new Response(false, "Unable to open section.", null);
        }
    }

    private Response handleCloseSection(Request clientRequest) {

        if (authenticatedUser == null || !"MANAGEMENT".equals(authenticatedUser.getRole())) {
            return new Response(false, "Management permission required.", null);
        }

        try {
            JsonObject requestData = clientRequest.getData();
            if (requestData == null || !requestData.has("sectionId")
                    || requestData.get("sectionId").isJsonNull()
                    || !requestData.get("sectionId").isJsonPrimitive()
                    || !requestData.get("sectionId").getAsJsonPrimitive().isNumber()) {
                return new Response(false, "Valid sectionId is required.", null);
            }

            int sectionId = requestData.get("sectionId").getAsInt();
            boolean sectionUpdated = courseService.closeSection(sectionId);
            return sectionUpdated
                    ? new Response(true, "Section closed successfully.", null)
                    : new Response(false, "Section not found.", null);

        } catch (IllegalArgumentException e) {
            return new Response(false, e.getMessage(), null);
        } catch (SQLException e) {
            e.printStackTrace();
            return new Response(false, "Unable to close section.", null);
        }
    }

    private Response handleUpdateCapacity(Request clientRequest) {

        if (authenticatedUser == null || !"MANAGEMENT".equals(authenticatedUser.getRole())) {
            return new Response(false, "Management permission required.", null);
        }

        try {
            JsonObject requestData = clientRequest.getData();
            if (requestData == null || !requestData.has("sectionId") || !requestData.has("maxCapacity")
                    || requestData.get("sectionId").isJsonNull() || requestData.get("maxCapacity").isJsonNull()
                    || !requestData.get("sectionId").isJsonPrimitive()
                    || !requestData.get("sectionId").getAsJsonPrimitive().isNumber()
                    || !requestData.get("maxCapacity").isJsonPrimitive()
                    || !requestData.get("maxCapacity").getAsJsonPrimitive().isNumber()) {
                return new Response(false, "Valid sectionId and maxCapacity are required.", null);
            }

            int sectionId = requestData.get("sectionId").getAsInt();
            int maxCapacity = requestData.get("maxCapacity").getAsInt();
            boolean capacityUpdated = courseService.updateCapacity(sectionId, maxCapacity);

            return capacityUpdated
                    ? new Response(true, "Capacity updated successfully.", null)
                    : new Response(false, "Section not found.", null);

        } catch (IllegalArgumentException e) {
            return new Response(false, e.getMessage(), null);
        } catch (SQLException e) {
            e.printStackTrace();
            return new Response(false, "Unable to update capacity.", null);
        }
    }

    private Response handleGetSectionRegistrations(Request clientRequest) {

        if (authenticatedUser == null
                || !"MANAGEMENT".equals(authenticatedUser.getRole())) {

            return new Response(
                    false,
                    "Management permission required.",
                    null);
        }

        try {
            JsonObject requestData = clientRequest.getData();

            if (requestData == null
                    || !requestData.has("sectionId")
                    || requestData.get("sectionId").isJsonNull()
                    || !requestData.get("sectionId").isJsonPrimitive()
                    || !requestData.get("sectionId")
                            .getAsJsonPrimitive().isNumber()) {

                return new Response(
                        false,
                        "Valid sectionId is required.",
                        null);
            }

            int sectionId = requestData.get("sectionId").getAsInt();

            if (sectionId <= 0) {
                return new Response(
                        false,
                        "Invalid section ID.",
                        null);
            }

            var registrationList = registrationService.getRegistrationsBySectionId(sectionId);

            JsonArray registrationJsonArray = new JsonArray();

            for (var registration : registrationList) {

                JsonObject registrationData = new JsonObject();

                registrationData.addProperty(
                        "registrationId",
                        (Integer) registration.get("registrationId"));

                registrationData.addProperty(
                        "studentId",
                        (Integer) registration.get("studentId"));

                registrationData.addProperty(
                        "studentName",
                        (String) registration.get("studentName"));

                registrationData.addProperty(
                        "status",
                        (String) registration.get("status"));

                registrationData.addProperty(
                        "registeredAt",
                        (String) registration.get("registeredAt"));

                registrationJsonArray.add(registrationData);
            }

            return new Response(
                    true,
                    "Section registrations retrieved successfully.",
                    registrationJsonArray);

        } catch (IllegalArgumentException e) {

            return new Response(false, e.getMessage(), null);

        } catch (SQLException e) {

            e.printStackTrace();

            return new Response(
                    false,
                    "Unable to retrieve section registrations.",
                    null);
        }
    }
    
    private Response handleCompleteRegistration(Request clientRequest) {

        if (authenticatedUser == null
                || !"MANAGEMENT".equals(authenticatedUser.getRole())) {

            return new Response(false, "Management permission required.", null);
        }

        try {
            JsonObject requestData = clientRequest.getData();

            if (requestData == null
                    || !requestData.has("studentId")
                    || !requestData.has("sectionId")) {

                return new Response(false, "Student ID and Section ID are required.", null);
            }

            int studentId = requestData.get("studentId").getAsInt();
            int sectionId = requestData.get("sectionId").getAsInt();

            String result = registrationService.completeRegistration(
                    studentId, sectionId
            );

            boolean completed = "Course completed successfully".equals(result);

            return new Response(completed, result, null);

        } catch (SQLException e) {
            e.printStackTrace();
            return new Response(false, "Unable to complete registration.", null);
        } catch (RuntimeException e) {
            return new Response(false, "Invalid completion request.", null);
        }
    }

}