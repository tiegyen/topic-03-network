package com.course.registration.client.service;

import com.course.registration.common.protocol.MessageType;
import com.course.registration.common.protocol.Request;
import com.course.registration.common.protocol.Response;
import com.course.registration.client.tcp.TcpClient;
import com.google.gson.JsonObject;

import java.io.IOException;

public class StudentService 
{
	private final TcpClient tcpClient = new TcpClient();
	
	public void connect() throws IOException 
	{
		tcpClient.connect();
	}
	
	public Response login(String username, String password) throws IOException 
	{
		JsonObject data = new JsonObject();
		data.addProperty("username", username);
		data.addProperty("password", password);
		
		Request request = new Request(MessageType.LOGIN, data);
		
		return tcpClient.sendRequest(request);
	}
	
	public Response getCourses() throws IOException 
	{
		Request request = new Request(MessageType.GET_COURSES, new JsonObject());
		return tcpClient.sendRequest(request);
	}
	
	public Response getCourseSections(int courseId) throws IOException
	{
		JsonObject data = new JsonObject();
		
		data.addProperty("courseId", courseId);
		
		Request request = new Request(MessageType.GET_COURSE_SECTIONS, data);
		
		return tcpClient.sendRequest(request);
	}
	
	public Response registerSection(int sectionId) throws IOException {
	    JsonObject data = new JsonObject();
	    data.addProperty("sectionId", sectionId);

	    return tcpClient.sendRequest(
	            new Request(MessageType.REGISTER_SECTION, data)
	    );
	}

	public Response cancelRegistration(int sectionId) throws IOException {
	    JsonObject data = new JsonObject();
	    data.addProperty("sectionId", sectionId);

	    return tcpClient.sendRequest(
	            new Request(MessageType.CANCEL_REGISTRATION, data)
	    );
	}
	
	public void disconnect() 
	{
		tcpClient.close();
	}
	
	public Response getRegistrations() throws IOException {

	    Request request = new Request(
	            MessageType.GET_REGISTRATIONS,
	            new JsonObject()
	    );

	    return tcpClient.sendRequest(request);
	}
	
	

}
