package com.course.registration.server.tcp;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class TcpServer {

    public static void main(String[] args) 
    {
        TcpServer server = new TcpServer();
        server.start();
    }

    private static final int PORT = 5000;
    private static final int MAX_CLIENT = 20;

    private final ExecutorService clientPool = 
        Executors.newFixedThreadPool(MAX_CLIENT);

    public void start()
    {
    try (ServerSocket serverSocket = new ServerSocket(PORT))
    {
        System.out.println("TCP server is running on port " + PORT);

        while (true)
        {
            Socket clientSocket = serverSocket.accept();

            System.out.println("Client connected : " + clientSocket.getInetAddress());
        
            ClientHandler clientHandler = new ClientHandler(clientSocket);

            clientPool.execute(clientHandler);

        }
    } catch (IOException e)
    {
        System.err.println("TCP server error: " + e.getMessage());
    }
    clientPool.shutdown();
    
}


}
