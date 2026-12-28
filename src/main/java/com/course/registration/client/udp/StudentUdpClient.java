package com.course.registration.client.udp;

import com.course.registration.common.config.NetworkConfig;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;
import java.io.IOException;
import com.course.registration.common.protocol.UdpMessage;
import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;

public class StudentUdpClient implements AutoCloseable {

    private final String serverHost;
    private final int serverPort;
    private final int clientListenPort;
    private volatile boolean isRunning;
    private Thread udpListenerThread;
    private DatagramSocket udpSocket;
    private final Gson gson = new Gson();

    private int currentStudentId = -1;

    public StudentUdpClient() {
        this(NetworkConfig.SERVER_HOST, NetworkConfig.UDP_PORT, 0);
    }

    public StudentUdpClient(String serverHost, int serverPort, int clientListenPort) {
        this.serverHost = serverHost;
        this.serverPort = serverPort;
        this.clientListenPort = clientListenPort;
    }

    public synchronized void start(int studentId, Consumer<UdpMessage> onNotification) throws IOException {

        if (isRunning) {
            return;
        }

        DatagramSocket udpListeningSocket;

        try {
            udpSocket = new DatagramSocket(clientListenPort);
            udpListeningSocket = udpSocket;
            currentStudentId = studentId;
            isRunning = true;

            sendToServer(new UdpMessage(
                    "REGISTER",
                    studentId,
                    null,
                    0,
                    null,
                    null));
        } catch (IOException e) {
            isRunning = false;

            if (udpSocket != null && !udpSocket.isClosed()) {
                udpSocket.close();
            }
            udpSocket = null;
            currentStudentId = -1;
            throw e;
        }

        udpListenerThread = new Thread(() -> {
            byte[] receiveBuffer = new byte[2048];
            while (isRunning) {
                try {
                    DatagramPacket receivedPacket = new DatagramPacket(receiveBuffer, receiveBuffer.length);
                    udpListeningSocket.receive(receivedPacket);

                    String receivedJson = new String(
                            receivedPacket.getData(),
                            receivedPacket.getOffset(),
                            receivedPacket.getLength(),
                            StandardCharsets.UTF_8).trim();

                    try {
                        UdpMessage udpMessage = gson.fromJson(receivedJson, UdpMessage.class);

                        if (onNotification != null
                                && udpMessage != null
                                && udpMessage.getType() != null) {
                            onNotification.accept(udpMessage);
                        }

                    } catch (JsonSyntaxException e) {
                        System.err.println("Invalid UDP notification: " + e.getMessage());
                    }

                } catch (SocketException e) {
                    if (isRunning) {
                        System.err.println("UDP Client socket error: " + e.getMessage());
                    }
                    break;
                } catch (IOException e) {
                    if (isRunning) {
                        System.err.println("UDP client receive error: " + e.getMessage());
                    }
                    break;
                }
            }
        }, "student-udp-listener");

        udpListenerThread.setDaemon(true);
        udpListenerThread.start();
    }

    private void sendToServer(UdpMessage message) throws IOException {
        if (udpSocket == null || udpSocket.isClosed()) {
            return;
        }

        String messageJson = gson.toJson(message);
        byte[] messageBytes = messageJson.getBytes(StandardCharsets.UTF_8);

        InetAddress serverAddress = InetAddress.getByName(serverHost);

        DatagramPacket sendPacket = new DatagramPacket(
                messageBytes,
                messageBytes.length,
                serverAddress,
                serverPort);

        udpSocket.send(sendPacket);
    }

    public boolean isRunning() {
        return isRunning && udpSocket != null && !udpSocket.isClosed();
    }

    public int getLocalPort() {
        if (udpSocket == null || udpSocket.isClosed()) {
            return -1;
        }
        return udpSocket.getLocalPort();
    }

    @Override
    public synchronized void close() {
        if (!isRunning && udpSocket == null) {
            return;
        }

        isRunning = false;

        if (udpSocket != null && !udpSocket.isClosed()) {
            if (currentStudentId >= 0) {
                try {
                    sendToServer(new UdpMessage(
                            "UNREGISTER",
                            currentStudentId,
                            null,
                            0,
                            null,
                            null));
                } catch (IOException ignored) {

                }
            }
            udpSocket.close();
        }
        udpSocket = null;
        currentStudentId = -1;

        if (udpListenerThread != null) {
            udpListenerThread.interrupt();
            udpListenerThread = null;
        }
    }
}