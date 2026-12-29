package com.course.registration.client.service;

import com.course.registration.client.tcp.TcpClient;
import com.course.registration.common.protocol.MessageType;
import com.course.registration.common.protocol.Request;
import com.course.registration.common.protocol.Response;
import com.google.gson.JsonObject;
import java.io.*;

public class ManagementService implements AutoCloseable {

    private final TcpClient tcpClient;
    
    public ManagementService() {
        this(new TcpClient());
    }

    public ManagementService(TcpClient tcpClient) {
        if (tcpClient == null) {
            throw new IllegalArgumentException("TcpClient must not be null");
        }
        this.tcpClient = tcpClient;
    }

   

    public void connect() throws Exception {
        if (!tcpClient.isConnected()) {
            tcpClient.connect();
        }
    }

    public boolean isConnected() {
        return tcpClient.isConnected();
    }

    private Response send(MessageType type, JsonObject data) throws Exception {
        connect();
        Request request = new Request(type, data != null ? data : new JsonObject());
        return tcpClient.sendRequest(request);
    }

    

    public Response login(String username, String password) throws Exception {
        JsonObject data = new JsonObject();
        data.addProperty("username", username);
        data.addProperty("password", password);
        return send(MessageType.LOGIN, data);
    }

    

    public Response getCourses() throws Exception {
        return send(MessageType.GET_COURSES, new JsonObject());
    }

    public Response getCourseSections(int courseId) throws Exception {
        JsonObject data = new JsonObject();
        data.addProperty("courseId", courseId);
        return send(MessageType.GET_COURSE_SECTIONS, data);
    }

   

    public Response openSection(int sectionId) throws Exception {
        return sendSectionRequest(MessageType.OPEN_SECTION, sectionId);
    }

    public Response closeSection(int sectionId) throws Exception {
        return sendSectionRequest(MessageType.CLOSE_SECTION, sectionId);
    }

    private Response sendSectionRequest(MessageType type, int sectionId) throws Exception {
        JsonObject data = new JsonObject();
        data.addProperty("sectionId", sectionId);
        return send(type, data);
    }

  

    public Response updateCapacity(int sectionId, int maxCapacity) throws Exception {
        if (maxCapacity <= 0) {
            throw new IllegalArgumentException("Max capacity must be greater than 0");
        }
        JsonObject data = new JsonObject();
        data.addProperty("sectionId", sectionId);
        data.addProperty("maxCapacity", maxCapacity);
        return send(MessageType.UPDATE_SECTION_CAPACITY, data);
    }

    

    public Response getSectionRegistrations(int sectionId) throws Exception {
        JsonObject data = new JsonObject();
        data.addProperty("sectionId", sectionId);
        return send(MessageType.GET_SECTION_REGISTRATIONS, data);
    }
    
    public Response completeRegistration(int studentId, int sectionId)
            throws IOException {

        JsonObject data = new JsonObject();
        data.addProperty("studentId", studentId);
        data.addProperty("sectionId", sectionId);

        Request request = new Request(
                MessageType.COMPLETE_REGISTRATION,
                data
        );

        return tcpClient.sendRequest(request);
    }


    @Override
    public void close() {
        if (tcpClient != null) {
            tcpClient.close();
        }
    }
}