package com.course.registration.common.protocol;

import com.google.gson.JsonElement;

public class Response {

    private boolean success;
    private String message;
    private JsonElement data;

    public Response() {
    }

    public Response(boolean success, String message, JsonElement data) {
        this.success = success;
        this.message = message;
        this.data = data;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public JsonElement getData() {
        return data;
    }

    public void setData(JsonElement data) {
        this.data = data;
    }
}