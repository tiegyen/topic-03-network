package com.course.registration.server.tcp;

import com.course.registration.common.config.NetworkConfig;
import com.course.registration.server.udp.UDPServer;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.SocketException;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class TcpServer implements AutoCloseable{

    private final ExecutorService clientPool = Executors.newFixedThreadPool(NetworkConfig.MAX_CLIENT);

    private final UDPServer udpServer;

    private ServerSocket serverSocket;
    private volatile boolean running;

    public TcpServer() {
        this.udpServer = new UDPServer();
    }

    public static void main(String[] args) {
        TcpServer server = new TcpServer();

        Runtime.getRuntime().addShutdownHook(new Thread(server::close));
        server.start();
    }

    public void start() 
    {
       
        try 
        {
            udpServer.start();

            serverSocket = new ServerSocket(NetworkConfig.TCP_PORT);
            running = true;

            System.out.println("TCP server is running on port " + NetworkConfig.TCP_PORT);

            while (running)
            {
                Socket clientSocket = serverSocket.accept();

                System.out.println("TCP Client connected: " + clientSocket.getRemoteSocketAddress());

                ClientHandler clientHandler = new ClientHandler(clientSocket, udpServer);
                clientPool.execute(clientHandler);
            }
        }
        catch (SocketException e)
        {
            if (running)
            {
                System.err.println("TCP socket error: " + e.getMessage());
            }
            else
            {
                System.err.println("Server startup/socket error: " + e.getMessage());
            }
        }
        catch (IOException e)
        {
            System.err.println("TCP server error: " + e.getMessage());
        }
        finally
        {
            close();
        }
    }

    @Override 
    public void close()
    {
        running = false;

        if (serverSocket != null && !serverSocket.isClosed())
        {
            try
            {
                serverSocket.close();
            }
            catch (IOException e)
            {
                System.err.println("Error closing TCP server: " + e.getMessage());
            }
        }
        udpServer.close();
        clientPool.shutdown();

        System.out.println("TCP server stopped.");
    }
}