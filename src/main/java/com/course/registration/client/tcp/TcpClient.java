package com.course.registration.client.tcp;

import com.course.registration.common.protocol.Request;
import com.course.registration.common.protocol.Response;
import com.google.gson.Gson;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

public class TcpClient implements AutoCloseable
{
	
	private static final String HOST = "localhost";
	private static final int PORT = 5002;
	
	private final Gson gson = new Gson();
	
	private Socket socket;
	private BufferedReader reader;
	private PrintWriter writer;
	
	public void connect() throws IOException 
	{
		if (socket != null && !socket.isClosed())
		{
			return;
		}
		
		socket = new Socket(HOST, PORT);
		
		reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
		
		writer = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
		
		System.out.println("Connected to TCP Server");
	}
	
	public synchronized Response sendRequest(Request request) throws IOException
	{
		if (socket == null || socket.isClosed() || !socket.isConnected())
		{
			throw new IOException("TCP connection is not available");
		}
		
		String requestJson = gson.toJson(request);
		
		writer.println(requestJson);
		
		if(writer.checkError())
		{
			throw new IOException("Unable to send request");
		}
		String responseJson = reader.readLine();

		if (responseJson == null) {
		    throw new IOException("Server disconnected");
		}

		System.out.println("SERVER RAW RESPONSE: " + responseJson);

		return gson.fromJson(responseJson, Response.class);
		
//		if (responseJson == null)
//		{
//			throw new IOException("Server disconnected");
//		}
//		
//		return gson.fromJson(responseJson, Response.class);
	}
	
	public boolean isConnected()
	{
		return socket != null && socket.isConnected() && !socket.isClosed();
	}


    public void close()
    {
        try 
        {
        	if (socket != null && !socket.isClosed())
        	{
        		socket.close();
        	}
        }
        catch (IOException e)
        {
        	System.err.println("Error closing TCP connection: " + e.getMessage());
        }
    }
}
