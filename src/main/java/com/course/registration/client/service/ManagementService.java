
package com.course.registration.client.service;

import com.course.registration.client.tcp.TcpClient;
import com.course.registration.common.protocol.MessageType;
import com.course.registration.common.protocol.Request;
import com.course.registration.common.protocol.Response;
import com.google.gson.JsonObject;

/**
 * Business service for Management Client.
 *
 * All requests are sent through the shared TcpClient implementation.
 * No direct database access from Client.
 *
 * TODO:
 * Complete Management API integration with TCP Server.
 */
public class ManagementService implements AutoCloseable {

    private final TcpClient tcpClient;

    // ================= CONSTRUCTOR =================

    public ManagementService() {
        this(new TcpClient());
    }

    public ManagementService(TcpClient tcpClient) {
        // TODO 1:
        // Receive the existing TcpClient instance.
        // Do not create another TCP client implementation.
        this.tcpClient = tcpClient;
    }

    // ================= CONNECTION =================

    public void connect() throws Exception {

        // TODO 2:
        // Check whether TCP connection is already established.
        // Connect to the server only when necessary.

        if (!tcpClient.isConnected()) {
            tcpClient.connect();
        }
    }

    // ================= AUTHENTICATION =================

    public Response login(String username, String password)
            throws Exception {

        // TODO 3:
        // Build LOGIN request using username and password.
        // Send request through TcpClient.
        // Server is responsible for authentication and role validation.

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

        // TODO 4:
        // Send GET_COURSES request.
        // Server should return the list of available courses.

        Request request = new Request(
                MessageType.GET_COURSES,
                new JsonObject()
        );

        return tcpClient.sendRequest(request);
    }

    public Response getCourseSections(int courseId)
            throws Exception {

        // TODO 5:
        // Send GET_COURSE_SECTIONS request.
        // Server should return sections belonging to this course.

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

        // TODO 6:
        // Request server to open the selected section.
        // Server should validate the section before updating its status.

        return sendSectionRequest(
                MessageType.OPEN_SECTION,
                sectionId
        );
    }

    public Response closeSection(int sectionId)
            throws Exception {

        // TODO 7:
        // Request server to close the selected section.
        // Server should validate the section before updating its status.

        return sendSectionRequest(
                MessageType.CLOSE_SECTION,
                sectionId
        );
    }

    private Response sendSectionRequest(
            MessageType type,
            int sectionId
    ) throws Exception {

        // TODO 8:
        // Build a common section request.
        // Reuse this method for OPEN_SECTION and CLOSE_SECTION.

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

        // TODO 9:
        // Send UPDATE_SECTION_CAPACITY request.
        //
        // Server should validate:
        // - Section exists.
        // - New capacity is greater than zero.
        // - New capacity is not lower than current enrolled count.
        //
        // Update the database only on the Server side.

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

        // TODO 10:
        // Send GET_SECTION_REGISTRATIONS request.
        //
        // Server should return registration information
        // belonging to the selected section.
        //
        // Management Client must not query the database directly.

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

        // TODO 11:
        // Close the TCP connection when Management Client exits
        // or when the user logs out.

        tcpClient.close();
    }
}
