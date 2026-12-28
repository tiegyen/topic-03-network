package com.course.registration.client.tcp;

import com.course.registration.common.protocol.Request;
import com.course.registration.common.protocol.Response;
import com.google.gson.Gson;
import com.course.registration.common.config.NetworkConfig;
import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

public class TcpClient implements AutoCloseable {

	private final Gson gson = new Gson();

	private Socket serverSocket;
	private BufferedReader serverReader;
	private PrintWriter serverWriter;

	public void connect() throws IOException {
		if (serverSocket != null && !serverSocket.isClosed() && serverSocket.isConnected()) {
			return;
		}

		serverSocket = new Socket(NetworkConfig.SERVER_HOST, NetworkConfig.TCP_PORT);

		serverReader = new BufferedReader(new InputStreamReader(serverSocket.getInputStream(), StandardCharsets.UTF_8));

		serverWriter = new PrintWriter(new OutputStreamWriter(serverSocket.getOutputStream(), StandardCharsets.UTF_8),
				true);

		System.out.println("Connected to TCP Server");
	}

	public synchronized Response sendRequest(Request request) throws IOException {
		if (serverSocket == null || serverSocket.isClosed() || !serverSocket.isConnected()) {
			throw new IOException("TCP connection is not available");
		}

		String requestJson = gson.toJson(request);

		serverWriter.println(requestJson);

		if (serverWriter.checkError()) {
			throw new IOException("Unable to send request");
		}
		String responseJson = serverReader.readLine();

		if (responseJson == null) {
			throw new IOException("Server disconnected");
		}

		// System.out.println("SERVER RAW RESPONSE: " + responseJson);

		return gson.fromJson(responseJson, Response.class);

	}

	public boolean isConnected() {
		return serverSocket != null && serverSocket.isConnected() && !serverSocket.isClosed();
	}

	public void close() {
		try {
			if (serverSocket != null && !serverSocket.isClosed()) {
				serverSocket.close();
			}
		} catch (IOException e) {
			System.err.println("Error closing TCP connection: " + e.getMessage());
		} finally {
			serverSocket = null;
			serverReader = null;
			serverWriter = null;
		}
	}
}
