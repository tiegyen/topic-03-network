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

    private final Socket clientSocket;
    private final UDPServer udpServer;

    private final Gson gson = new Gson();
    private final AuthService authService = new AuthService();
    private final CourseService courseService = new CourseService();
    private final RegistrationService registrationService = new RegistrationService();

    private User authenticatedUser;

    public ClientHandler(Socket clientSocket) {
        this(clientSocket, null);
    }

    public ClientHandler(Socket clientSocket, UDPServer udpServer) {
        this.clientSocket = clientSocket;
        this.udpServer = udpServer;
    }

    @Override
    public void run() {
        try (
            Socket socket = clientSocket;
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            PrintWriter writer = new PrintWriter(
                    new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true)
        ) {
            System.out.println("Handling client: " + socket.getInetAddress());
            String line;
            while ((line = reader.readLine()) != null) {
                // System.out.println("--TCP request--");
                // System.out.println("Client: " + socket.getInetAddress());
                // System.out.println("Received JSON: " + line);

                try {
                    Request request = gson.fromJson(line, Request.class);
                    // System.out.println("Request type: " + (request != null ? request.getType() : "null"));

                    Response response = processRequest(request);
                    String jsonResponse = gson.toJson(response);

                    // System.out.println("Response: " + jsonResponse);
                    writer.println(jsonResponse);

                } catch (JsonSyntaxException | IllegalArgumentException e) {
                    Response response = new Response(false, "Invalid request: " + e.getMessage(), null);
                    String jsonResponseToError = gson.toJson(response);
                    System.out.println("Request error: " + e.getMessage());
                    writer.println(jsonResponseToError);
                }
            }
        } catch (IOException e) {
            System.err.println("Client connection error: " + e.getMessage());
        } finally {
            System.out.println("Client disconnected: " + clientSocket.getInetAddress());
        }
    }

    private Response processRequest(Request request) throws IllegalArgumentException {
        if (request == null || request.getType() == null) {
            return new Response(false, "Request type is missing", null);
        }
        switch (request.getType()) {
            case LOGIN:
                return handleLogin(request);
            case GET_COURSES:
                return handleGetCourses();
            case GET_COURSE_SECTIONS:
                return handleGetCourseSections(request);
            case REGISTER_SECTION:
                return handleRegisterSection(request);
            case CANCEL_REGISTRATION:
                return handleCancelRegistration(request);
            case GET_REGISTRATIONS:
                return handleGetRegistrations();
            case OPEN_SECTION:
                return handleOpenSection(request);
            case CLOSE_SECTION:
                return handleCloseSection(request);
            case UPDATE_SECTION_CAPACITY:
                return handleUpdateCapacity(request);
            case GET_SECTION_REGISTRATIONS:
                return handleGetSectionRegistrations(request);
            default:
                return new Response(false, "This function has not been added yet.", null);
        }
    }

    
    protected void notifyCourseOpened(int sectionId, String sectionCode, String courseName) {
        if (udpServer != null) {
            udpServer.broadcastCourseOpened(sectionId, sectionCode, courseName);
        }
    }

    private Response handleLogin(Request request) {
        try {
            JsonObject data = request.getData();

            if (data == null || !data.has("username") || !data.has("password")
                    || data.get("username").isJsonNull() || data.get("password").isJsonNull()) {
                return new Response(false, "Username and password are required", null);
            }

            if (!data.get("username").isJsonPrimitive()
                    || !data.get("username").getAsJsonPrimitive().isString()
                    || !data.get("password").isJsonPrimitive()
                    || !data.get("password").getAsJsonPrimitive().isString()) {
                return new Response(false, "Invalid username or password format", null);
            }

            String username = data.get("username").getAsString();
            String password = data.get("password").getAsString();

            var result = authService.login(username, password);
            if (result.isEmpty()) {
                return new Response(false, "Invalid username or password", null);
            }

            User user = result.get();
            authenticatedUser = user;

            JsonObject userData = new JsonObject();
            userData.addProperty("userId", user.getUserId());
            userData.addProperty("username", user.getUsername());
            userData.addProperty("role", user.getRole());

            return new Response(true, "login successfully", userData);

        } catch (SQLException | GeneralSecurityException e) {
            e.printStackTrace();
            return new Response(false, "Login failed", null);
        }
    }

    private Response handleGetCourses() {
        try {
            var courses = courseService.getAllCourses();
            JsonArray courseArray = new JsonArray();

            for (Course course : courses) {
                JsonObject courseData = new JsonObject();
                courseData.addProperty("courseId", course.getCourseId());
                courseData.addProperty("courseCode", course.getCourseCode());
                courseData.addProperty("credits", course.getCredits());
                courseData.addProperty("courseName", course.getCourseName());
                courseArray.add(courseData);
            }

            return new Response(true, "Courses retrieved successfully", courseArray);

        } catch (SQLException e) {
            e.printStackTrace();
            return new Response(false, "unable to retrieve courses", null);
        }
    }

    private Response handleGetCourseSections(Request request) {
        try {
            JsonObject data = request.getData();
            if (data == null || !data.has("courseId")
                    || data.get("courseId").isJsonNull()
                    || !data.get("courseId").isJsonPrimitive()
                    || !data.get("courseId").getAsJsonPrimitive().isNumber()) {
                return new Response(false, "Valid courseId is required", null);
            }

            int courseId = data.get("courseId").getAsInt();
            var sections = courseService.getSectionsByCourseId(courseId);
            JsonArray sectionArray = new JsonArray();

            for (CourseSection section : sections) {
                JsonObject sectionData = new JsonObject();
                sectionData.addProperty("sectionId", section.getSectionId());
                sectionData.addProperty("sectionCode", section.getSectionCode());
                sectionData.addProperty("semester", section.getSemester());
                sectionData.addProperty("academicYear", section.getAcademicYear());
                sectionData.addProperty("maxCapacity", section.getMaxCapacity());
                sectionData.addProperty("status", section.getStatus());
                sectionData.addProperty("courseId", section.getCourseId());
                sectionArray.add(sectionData);
            }

            return new Response(true, "Course section retrieved successfully", sectionArray);

        } catch (IllegalArgumentException e) {
            return new Response(false, "Invalid courseId", null);
        } catch (SQLException e) {
            e.printStackTrace();
            return new Response(false, "Unable to retrieve course sections", null);
        }
    }

    private Response handleRegisterSection(Request request) {
        if (authenticatedUser == null) {
            return new Response(false, "Please login before registering a course section.", null);
        }
        if (!"STUDENT".equals(authenticatedUser.getRole())) {
            return new Response(false, "Only student can register course section.", null);
        }

        try {
            JsonObject data = request.getData();
            if (data == null || !data.has("sectionId")
                    || data.get("sectionId").isJsonNull()
                    || !data.get("sectionId").isJsonPrimitive()
                    || !data.get("sectionId").getAsJsonPrimitive().isNumber()) {
                return new Response(false, "Valid sectionId is required.", null);
            }

            int sectionId = data.get("sectionId").getAsInt();
            if (sectionId <= 0) {
                return new Response(false, "Invalid section ID.", null);
            }

            int studentId = authenticatedUser.getUserId();

            String result = registrationService.registerSection(
                    studentId,
                    sectionId
            );

            boolean success = "Registration successfully".equals(result);

            if (success && udpServer != null) {
                try {
                    String[] info = courseService.getSectionNotificationInfo(sectionId);

                    if (info != null && info.length >= 2) {
                        String sectionCode = info[0] == null ? "" : info[0];
                        String courseName = info[1] == null ? "" : info[1];

                        udpServer.broadcastStudentRegistered(
                                studentId,
                                authenticatedUser.getUsername(),
                                sectionId,
                                sectionCode,
                                courseName
                        );
                    }

                } catch (SQLException e) {
                    System.err.println(
                            "Registration succeeded, but notification data could not be retrieved: "
                            + e.getMessage()
                    );
                }
            }

            return new Response(success, result, null);

        } catch (SQLException e) {
            e.printStackTrace();
            return new Response(false, "Unable to register course section.", null);
        }
    }

    private Response handleCancelRegistration(Request request) {
        if (authenticatedUser == null) {
            return new Response(false, "Please login before cancelling registration.", null);
        }
        if (!"STUDENT".equals(authenticatedUser.getRole())) {
            return new Response(false, "Only student can cancel registrations.", null);
        }

        try {
            JsonObject data = request.getData();
            if (data == null || !data.has("sectionId")
                    || data.get("sectionId").isJsonNull()
                    || !data.get("sectionId").isJsonPrimitive()
                    || !data.get("sectionId").getAsJsonPrimitive().isNumber()) {
                return new Response(false, "Valid sectionId is required", null);
            }

            int sectionId = data.get("sectionId").getAsInt();
            if (sectionId <= 0) {
                return new Response(false, "Invalid sectionId", null);
            }

            int studentId = authenticatedUser.getUserId();

            String result = registrationService.cancelRegistration(
                    studentId,
                    sectionId
            );

            boolean success = "Cancellation successfully".equals(result);

            System.out.println(
                    "[TCP] Student " + studentId
                    + " cancelled Section " + sectionId
            );

            if (success && udpServer != null) {
            try {
                String[] info = courseService.getSectionNotificationInfo(sectionId);

                if (info != null && info.length >= 2) {
                    udpServer.broadcastStudentCancelled(
                            studentId,
                            authenticatedUser.getUsername(),
                            sectionId,
                            info[0],
                            info[1]
                    );
                }

            } catch (SQLException e) {
                System.err.println(
                        "Cancellation succeeded, but notification data could not be retrieved: "
                        + e.getMessage()
                );
            }
        }

            return new Response(success, result, null);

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
            var registrations = registrationService.getRegistrationsByStudentId(
                    authenticatedUser.getUserId()
            );

            JsonArray registrationArray = new JsonArray();
            for (RegistrationInfo registration : registrations) {
                JsonObject data = new JsonObject();
                data.addProperty("registrationId", registration.getRegistrationId());
                data.addProperty("sectionId", registration.getSectionId());
                data.addProperty("courseCode", registration.getCourseCode());
                data.addProperty("courseName", registration.getCourseName());
                data.addProperty("sectionCode", registration.getSectionCode());
                data.addProperty("semester", registration.getSemester());
                data.addProperty("academicYear", registration.getAcademicYear());
                data.addProperty("status", registration.getStatus());
                registrationArray.add(data);
            }

            return new Response(true, "Registrations retrieved successfully", registrationArray);

        } catch (SQLException e) {
            e.printStackTrace();
            return new Response(false, "Unable to retrieve registrations", null);
        }
    }

    private Response handleOpenSection(Request request) {
        if (authenticatedUser == null || !"MANAGEMENT".equals(authenticatedUser.getRole())) {
            return new Response(false, "Management permission required.", null);
        }

        try {
            JsonObject data = request.getData();
            if (data == null || !data.has("sectionId")
                    || data.get("sectionId").isJsonNull()
                    || !data.get("sectionId").isJsonPrimitive()
                    || !data.get("sectionId").getAsJsonPrimitive().isNumber()) {
                return new Response(false, "Valid sectionId is required.", null);
            }

            int sectionId = data.get("sectionId").getAsInt();
            boolean updated = courseService.openSection(sectionId);
            if (!updated) {
                return new Response(false, "Section not found.", null);
            }

            String[] info = courseService.getSectionNotificationInfo(sectionId);
            String sectionCode = (info != null && info[0] != null) ? info[0] : "";
            String courseName = (info != null && info[1] != null) ? info[1] : "";
            notifyCourseOpened(sectionId, sectionCode, courseName);

            return new Response(true, "Section opened successfully.", null);

        } catch (IllegalArgumentException e) {
            return new Response(false, e.getMessage(), null);
        } catch (SQLException e) {
            e.printStackTrace();
            return new Response(false, "Unable to open section.", null);
        }
    }

    private Response handleCloseSection(Request request) {
        if (authenticatedUser == null || !"MANAGEMENT".equals(authenticatedUser.getRole())) {
            return new Response(false, "Management permission required.", null);
        }

        try {
            JsonObject data = request.getData();
            if (data == null || !data.has("sectionId")
                    || data.get("sectionId").isJsonNull()
                    || !data.get("sectionId").isJsonPrimitive()
                    || !data.get("sectionId").getAsJsonPrimitive().isNumber()) {
                return new Response(false, "Valid sectionId is required.", null);
            }

            int sectionId = data.get("sectionId").getAsInt();
            boolean updated = courseService.closeSection(sectionId);
            return updated
                    ? new Response(true, "Section closed successfully.", null)
                    : new Response(false, "Section not found.", null);

        } catch (IllegalArgumentException e) {
            return new Response(false, e.getMessage(), null);
        } catch (SQLException e) {
            e.printStackTrace();
            return new Response(false, "Unable to close section.", null);
        }
    }

    private Response handleUpdateCapacity(Request request) {
        if (authenticatedUser == null || !"MANAGEMENT".equals(authenticatedUser.getRole())) {
            return new Response(false, "Management permission required.", null);
        }

        try {
            JsonObject data = request.getData();
            if (data == null || !data.has("sectionId") || !data.has("maxCapacity")
                    || data.get("sectionId").isJsonNull() || data.get("maxCapacity").isJsonNull()
                    || !data.get("sectionId").isJsonPrimitive()
                    || !data.get("sectionId").getAsJsonPrimitive().isNumber()
                    || !data.get("maxCapacity").isJsonPrimitive()
                    || !data.get("maxCapacity").getAsJsonPrimitive().isNumber()) {
                return new Response(false, "Valid sectionId and maxCapacity are required.", null);
            }

            int sectionId = data.get("sectionId").getAsInt();
            int maxCapacity = data.get("maxCapacity").getAsInt();
            boolean updated = courseService.updateCapacity(sectionId, maxCapacity);
            return updated
                    ? new Response(true, "Capacity updated successfully.", null)
                    : new Response(false, "Section not found.", null);

        } catch (IllegalArgumentException e) {
            return new Response(false, e.getMessage(), null);
        } catch (SQLException e) {
            e.printStackTrace();
            return new Response(false, "Unable to update capacity.", null);
        }
    }
    
    private Response handleGetSectionRegistrations(Request request) {

        if (authenticatedUser == null
                || !"MANAGEMENT".equals(authenticatedUser.getRole())) {

            return new Response(
                    false,
                    "Management permission required.",
                    null
            );
        }

        try {
            JsonObject data = request.getData();

            if (data == null
                    || !data.has("sectionId")
                    || data.get("sectionId").isJsonNull()
                    || !data.get("sectionId").isJsonPrimitive()
                    || !data.get("sectionId")
                            .getAsJsonPrimitive().isNumber()) {

                return new Response(
                        false,
                        "Valid sectionId is required.",
                        null
                );
            }

            int sectionId = data.get("sectionId").getAsInt();

            if (sectionId <= 0) {
                return new Response(
                        false,
                        "Invalid section ID.",
                        null
                );
            }

            var registrations =
                    registrationService.getRegistrationsBySectionId(sectionId);

            JsonArray registrationArray = new JsonArray();

            for (var registration : registrations) {

                JsonObject item = new JsonObject();

                item.addProperty(
                        "registrationId",
                        (Integer) registration.get("registrationId")
                );

                item.addProperty(
                        "studentId",
                        (Integer) registration.get("studentId")
                );

                item.addProperty(
                        "studentName",
                        (String) registration.get("studentName")
                );

                item.addProperty(
                        "status",
                        (String) registration.get("status")
                );

                item.addProperty(
                        "registeredAt",
                        (String) registration.get("registeredAt")
                );

                registrationArray.add(item);
            }

            return new Response(
                    true,
                    "Section registrations retrieved successfully.",
                    registrationArray
            );

        } catch (IllegalArgumentException e) {

            return new Response(false, e.getMessage(), null);

        } catch (SQLException e) {

            e.printStackTrace();

            return new Response(
                    false,
                    "Unable to retrieve section registrations.",
                    null
            );
        }
    }
    
}