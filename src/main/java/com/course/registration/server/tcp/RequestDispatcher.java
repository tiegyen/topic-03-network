
package com.course.registration.server.tcp;

import com.course.registration.common.protocol.Request;
import com.course.registration.common.protocol.Response;

public class RequestDispatcher {

    public Response dispatch(Request request, ClientHandler handler) {

        if (request == null || request.getType() == null) {
            return new Response(false, "Request type is missing", null);
        }

        switch (request.getType()) {

            case LOGIN:
                return handler.handleLogin(request);

            case GET_COURSES:
                return handler.handleGetCourses();

            case GET_COURSE_SECTIONS:
                return handler.handleGetCourseSections(request);

            case REGISTER_SECTION:
                return handler.handleRegisterSection(request);

            case CANCEL_REGISTRATION:
                return handler.handleCancelRegistration(request);

            case GET_REGISTRATIONS:
                return handler.handleGetRegistrations();

            case OPEN_SECTION:
                return handler.handleOpenSection(request);

            case CLOSE_SECTION:
                return handler.handleCloseSection(request);

            case UPDATE_SECTION_CAPACITY:
                return handler.handleUpdateCapacity(request);

            case GET_SECTION_REGISTRATIONS:
                return handler.handleGetSectionRegistrations(request);

            case COMPLETE_REGISTRATION:
                return handler.handleCompleteRegistration(request);

            default:
                return new Response(
                        false,
                        "This function has not been added yet.",
                        null);
        }
    }
}
