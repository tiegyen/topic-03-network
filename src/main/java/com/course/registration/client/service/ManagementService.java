
package com.course.registration.client.service;

import com.course.registration.client.tcp.TcpClient;
import com.course.registration.common.protocol.MessageType;
import com.course.registration.common.protocol.Request;
import com.course.registration.common.protocol.Response;
import com.google.gson.JsonObject;

/**
 * Business service for Management Client.
 *
 * All requests are sent through the shared TcpClient.
 * No direct database access from Client.
 */
public class ManagementService implements AutoCloseable {

    private final TcpClient tcpClient;

    // ================= CONSTRUCTOR =================

    public ManagementService() {
        this(new TcpClient());
    }

    public ManagementService(TcpClient tcpClient) {
        this.tcpClient = tcpClient;
    }

    // ================= CONNECTION =================

    public void connect() throws Exception {

        if (!tcpClient.isConnected()) {
            tcpClient.connect();
        }
    }

    // ================= AUTHENTICATION =================

    public Response login(String username, String password)
            throws Exception {

        JsonObject data = new JsonObject();

        data.addProperty("username", username);
        data.addProperty("password", password);

        Request request = new Request(
                MessageType.LOGIN,
                data
        );

        return tcpClient.sendRequest(request);
    }

    // ================= COURSE =================

    public Response getCourses() throws Exception {

        Request request = new Request(
                MessageType.GET_COURSES,
                new JsonObject()
        );

        return tcpClient.sendRequest(request);
    }

    public Response getCourseSections(int courseId)
            throws Exception {

        JsonObject data = new JsonObject();

        data.addProperty("courseId", courseId);

        Request request = new Request(
                MessageType.GET_COURSE_SECTIONS,
                data
        );

        return tcpClient.sendRequest(request);
    }

    // ================= SECTION MANAGEMENT =================

    public Response openSection(int sectionId)
            throws Exception {

        return sendSectionRequest(
                MessageType.OPEN_SECTION,
                sectionId
        );
    }

    public Response closeSection(int sectionId)
            throws Exception {

        return sendSectionRequest(
                MessageType.CLOSE_SECTION,
                sectionId
        );
    }

    private Response sendSectionRequest(
            MessageType type,
            int sectionId
    ) throws Exception {

        JsonObject data = new JsonObject();

        data.addProperty("sectionId", sectionId);

        Request request = new Request(type, data);

        return tcpClient.sendRequest(request);
    }

    // ================= CAPACITY =================

    public Response updateCapacity(
            int sectionId,
            int maxCapacity
    ) throws Exception {

        JsonObject data = new JsonObject();

        data.addProperty("sectionId", sectionId);
        data.addProperty("maxCapacity", maxCapacity);

        Request request = new Request(
                MessageType.UPDATE_SECTION_CAPACITY,
                data
        );

        return tcpClient.sendRequest(request);
    }

    // ================= REGISTRATIONS =================

    public Response getSectionRegistrations(int sectionId)
            throws Exception {

        JsonObject data = new JsonObject();

        data.addProperty("sectionId", sectionId);

        Request request = new Request(
                MessageType.GET_SECTION_REGISTRATIONS,
                data
        );

        return tcpClient.sendRequest(request);
    }

    // ================= DISCONNECT =================

    @Override
    public void close() {

        tcpClient.close();
    }
}
