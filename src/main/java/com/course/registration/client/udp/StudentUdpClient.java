package com.course.registration.client.udp;

import com.course.registration.common.config.NetworkConfig;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;
import java.io.IOException;

public class StudentUdpClient implements AutoCloseable {

    private final String serverHost;
    private final int serverPort;
    private final int listenPort;
    private volatile boolean running;
    private Thread listenerThread;
    private DatagramSocket clientSocket;
    
    private int currentStudentId = -1;

    public StudentUdpClient() {
        this(NetworkConfig.SERVER_HOST, NetworkConfig.UDP_PORT, 0);
    }

    public StudentUdpClient(String serverHost, int serverPort, int listenPort) {
        this.serverHost = serverHost;
        this.serverPort = serverPort;
        this.listenPort = listenPort;
    }

    public synchronized void start(int studentId, Consumer<String> onNotification) throws IOException {
        if (running) {
            return;
        }

        DatagramSocket listeningSocket;

        try 
        {
            clientSocket = new DatagramSocket(listenPort);
            listeningSocket = clientSocket;
            currentStudentId = studentId;
            running = true;

            sendToServer("REGISTER|" + studentId);
        }
        catch (IOException e)
        {
            running = false;

            if (clientSocket != null && !clientSocket.isClosed())
            {
                clientSocket.close();
            }
            clientSocket = null;
            currentStudentId = -1;
            throw e;
        }

        listenerThread = new Thread(() -> {
            byte[] buffer = new byte[2048];
            while (running) {
                try {
                    DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                    listeningSocket.receive(packet);

                    String message = new String(
                            packet.getData(),
                            packet.getOffset(),
                            packet.getLength(),
                            StandardCharsets.UTF_8
                    ).trim();

                    if (onNotification != null && !message.isEmpty()) {
                        onNotification.accept(message);
                    }

                } catch (SocketException e) {
                    if (running) {
                        System.err.println("UDP Client socket error: " + e.getMessage());
                    }
                    break;
                } catch (IOException e) {
                    if (running)
                    {
                        System.err.println("UDP client receive error: " + e.getMessage());
                    }
                    break;
                }
            }
        }, "student-udp-listener");

        listenerThread.setDaemon(true);
        listenerThread.start();
    }

    private void sendToServer(String payload) throws IOException {
        if (clientSocket == null || clientSocket.isClosed()) {
            return;
        }
        byte[] data = payload.getBytes(StandardCharsets.UTF_8);
        InetAddress serverAddress = InetAddress.getByName(serverHost);
        DatagramPacket packet = new DatagramPacket(
                data,
                data.length,
                serverAddress,
                serverPort
        );
        clientSocket.send(packet);
    }

    public boolean isRunning() {
        return running && clientSocket != null && !clientSocket.isClosed();
    }

    public int getLocalPort() {
        if (clientSocket == null || clientSocket.isClosed()) {
            return -1;
        }
        return clientSocket.getLocalPort();
    }

    @Override
    public synchronized void close() {
        if (!running && clientSocket == null) {
            return;
        }

        running = false;

        if (clientSocket != null && !clientSocket.isClosed()) {
            if (currentStudentId >= 0) {
                try {
                    sendToServer("UNREGISTER_STUDENT|" + currentStudentId);
                } catch (IOException ignored) {

                }
            }
            clientSocket.close();
        }
        clientSocket = null;
        currentStudentId = -1;

        if (listenerThread != null) {
            listenerThread.interrupt();
            listenerThread = null;
        }
    }
}