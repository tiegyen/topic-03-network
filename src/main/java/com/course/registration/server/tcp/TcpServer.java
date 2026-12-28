package com.course.registration.server.tcp;

import com.course.registration.common.config.NetworkConfig;
import com.course.registration.server.udp.UDPServer;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.SocketException;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class TcpServer implements AutoCloseable {

    private final ExecutorService clientThreadPool = Executors.newFixedThreadPool(NetworkConfig.MAX_CLIENT);

    private final UDPServer udpNotificationServer;

    private ServerSocket tcpServerSocket;
    private volatile boolean isRunning;

    public TcpServer() {
        this.udpNotificationServer = new UDPServer();
    }

    public static void main(String[] args) {
        TcpServer server = new TcpServer();

        Runtime.getRuntime().addShutdownHook(new Thread(server::close));
        server.start();
    }

    public void start() {

        try {
            udpNotificationServer.start();

            tcpServerSocket = new ServerSocket(NetworkConfig.TCP_PORT);
            isRunning = true;

            System.out.println("TCP server is running on port " + NetworkConfig.TCP_PORT);

            while (isRunning) {
                Socket clientSocket = tcpServerSocket.accept();

                System.out.println("TCP Client connected: " + clientSocket.getRemoteSocketAddress());

                ClientHandler clientHandler = new ClientHandler(clientSocket, udpNotificationServer);
                clientThreadPool.execute(clientHandler);
            }
        } catch (SocketException e) {
            if (isRunning) {
                System.err.println("TCP socket error: " + e.getMessage());
            } else {
                System.err.println("Server startup/socket error: " + e.getMessage());
            }
        } catch (IOException e) {
            System.err.println("TCP server error: " + e.getMessage());
        } finally {
            close();
        }
    }

    @Override
    public void close() {
        isRunning = false;

        if (tcpServerSocket != null && !tcpServerSocket.isClosed()) {
            try {
                tcpServerSocket.close();
            } catch (IOException e) {
                System.err.println("Error closing TCP server: " + e.getMessage());
            }
        }
        udpNotificationServer.close();
        clientThreadPool.shutdown();

        System.out.println("TCP server stopped.");
    }
}