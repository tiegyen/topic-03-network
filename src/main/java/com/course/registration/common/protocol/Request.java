package com.course.registration.common.protocol;

import com.google.gson.JsonObject;

public class Request {

    private MessageType type;
    private JsonObject data;

    public Request() {
    }

    public Request(MessageType type, JsonObject data) {
        this.type = type;
        this.data = data;
    }

    public MessageType getType() {
        return type;
    }

    public void setType(MessageType type) {
        this.type = type;
    }

    public JsonObject getData() {
        return data;
    }

    public void setData(JsonObject data) {
        this.data = data;
    }
}