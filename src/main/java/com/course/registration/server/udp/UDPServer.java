package com.course.registration.server.udp;

import com.course.registration.common.config.NetworkConfig;
import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import com.course.registration.common.protocol.UdpMessage;
import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;

public class UDPServer implements AutoCloseable {

    private final int serverPort;
    private final Set<ClientEndpoint> registeredStudentClients = ConcurrentHashMap.newKeySet();
    // endpoint for management
    private final Set<ClientEndpoint> registeredManagementClients = ConcurrentHashMap.newKeySet();

    private DatagramSocket udpServerSocket;
    private volatile boolean isRunning;
    private Thread udpReceiverThread;
    private final Gson gson = new Gson();

    public UDPServer() {
        this(NetworkConfig.UDP_PORT);
    }

    public UDPServer(int serverPort) {
        this.serverPort = serverPort;
    }

    public synchronized void start() throws SocketException {
        if (isRunning) {
            return;
        }

        udpServerSocket = new DatagramSocket(serverPort);
        isRunning = true;

        udpReceiverThread = new Thread(this::receiveLoop, "udp-notification-server");
        udpReceiverThread.setDaemon(true);
        udpReceiverThread.start();

        System.out.println("UDP Notification Server listening on port " + serverPort);
    }

    private void receiveLoop() {
        byte[] receiveBuffer = new byte[2048];

        while (isRunning) {
            try {
                DatagramPacket receivedPacket = new DatagramPacket(receiveBuffer, receiveBuffer.length);
                udpServerSocket.receive(receivedPacket);

                String receivedJson = new String(
                        receivedPacket.getData(),
                        receivedPacket.getOffset(),
                        receivedPacket.getLength(),
                        StandardCharsets.UTF_8);

                try {
                    UdpMessage udpMessage = gson.fromJson(receivedJson, UdpMessage.class);

                    if (udpMessage == null || udpMessage.getType() == null) {
                        continue;
                    }

                    ClientEndpoint clientEndpoint = new ClientEndpoint(
                            receivedPacket.getAddress(),
                            receivedPacket.getPort());

                    switch (udpMessage.getType()) {
                        case "REGISTER":
                            registeredStudentClients.add(clientEndpoint);
                            System.out.println("Registered Student UDP endpoint: "
                                    + clientEndpoint + " (Total: " + registeredStudentClients.size() + ")");
                            break;

                        case "UNREGISTER":
                            if (registeredStudentClients.remove(clientEndpoint)) {
                                System.out.println("Unregistered Student UDP endpoint: "
                                        + clientEndpoint + " (Total: " + registeredStudentClients.size() + ")");
                            }
                            break;

                        case "REGISTER_MANAGEMENT":
                            registeredManagementClients.add(clientEndpoint);
                            System.out.println("Registered Management UDP endpoint: "
                                    + clientEndpoint + " (Total: " + registeredManagementClients.size() + ")");
                            break;

                        case "UNREGISTER_MANAGEMENT":
                            if (registeredManagementClients.remove(clientEndpoint)) {
                                System.out.println("Unregistered Management UDP endpoint: "
                                        + clientEndpoint + " (Total: " + registeredManagementClients.size() + ")");
                            }
                            break;

                        default:
                            System.out.println("Unknown UDP message type: " + udpMessage.getType());
                            break;
                    }

                } catch (JsonSyntaxException e) {
                    System.err.println("Invalid UDP message: " + e.getMessage());
                }

            } catch (SocketException e) {
                if (isRunning) {
                    System.err.println("UDP Socket error: " + e.getMessage());
                }
                break;
            } catch (IOException e) {
                if (isRunning) {
                    System.err.println("UDP Receive error: " + e.getMessage());
                }
            }
        }
    }

    public void broadcastCourseOpened(int sectionId, String sectionCode, String courseName) {
        if (udpServerSocket == null || udpServerSocket.isClosed()) {
            System.err.println("UDP Server is not running.");
            return;
        }

        UdpMessage udpMessage = new UdpMessage(
                "COURSE_OPENED",
                0,
                null,
                sectionId,
                sectionCode,
                courseName);

        String messageJson = gson.toJson(udpMessage);
        byte[] messageBytes = messageJson.getBytes(StandardCharsets.UTF_8);

        for (ClientEndpoint clientEndpoint : registeredStudentClients) {
            try {
                DatagramPacket sendPacket = new DatagramPacket(
                        messageBytes,
                        messageBytes.length,
                        clientEndpoint.clientAddress,
                        clientEndpoint.clientPort);
                udpServerSocket.send(sendPacket);
                System.out.println(
                        "[UDP] Sending COURSE_OPENED: Section ID = "
                                + sectionId + ", Section Code = " + sectionCode);
            } catch (IOException e) {
                System.err.println("Cannot send UDP notification to "
                        + clientEndpoint + ": " + e.getMessage());
            }
        }
    }

    public void broadcastStudentRegistered(int studentId, String studentName, int sectionId, String sectionCode,
            String courseName) {
        if (udpServerSocket == null || udpServerSocket.isClosed()) {
            System.err.println("UDP Server is not running.");
            return;
        }

        UdpMessage udpMessage = new UdpMessage(
                "STUDENT_REGISTERED",
                studentId,
                studentName,
                sectionId,
                sectionCode,
                courseName);

        String messageJson = gson.toJson(udpMessage);
        byte[] messageBytes = messageJson.getBytes(StandardCharsets.UTF_8);

        for (ClientEndpoint clientEndpoint : registeredManagementClients) {
            try {
                DatagramPacket sendPacket = new DatagramPacket(messageBytes, messageBytes.length,
                        clientEndpoint.clientAddress,
                        clientEndpoint.clientPort);
                udpServerSocket.send(sendPacket);
                System.out.println(
                        "[UDP] Sending STUDENT_REGISTERED: Student ID = "
                                + studentId + ", Section ID = " + sectionId);
            } catch (IOException e) {
                System.err
                        .println("Cannot send registration notification to " + clientEndpoint + ": " + e.getMessage());
            }
        }

    }

    public void broadcastStudentCancelled(int studentId, String studentName, int sectionId, String sectionCode,
            String courseName) {
        if (udpServerSocket == null || udpServerSocket.isClosed()) {
            System.err.println("UDP Server is not running.");
            return;
        }

        UdpMessage udpMessage = new UdpMessage(
                "STUDENT_CANCELLED",
                studentId,
                studentName,
                sectionId,
                sectionCode,
                courseName);

        String messageJson = gson.toJson(udpMessage);
        byte[] messageBytes = messageJson.getBytes(StandardCharsets.UTF_8);

        for (ClientEndpoint clientEndpoint : registeredManagementClients) {

            try {
                DatagramPacket sendPacket = new DatagramPacket(messageBytes, messageBytes.length,
                        clientEndpoint.clientAddress, clientEndpoint.clientPort);
                udpServerSocket.send(sendPacket);

                System.out.println(
                        "[UDP] Sending STUDENT_CANCELLED: Student ID = " + studentId + ", Section ID = " + sectionId);
            } catch (IOException e) {
                System.err
                        .println("Cannot send cancellation notification to " + clientEndpoint + ": " + e.getMessage());
            }
        }

    }

    public int getRegisteredManagementCount() {
        return registeredManagementClients.size();
    }

    public int getRegisteredClientCount() {
        return registeredStudentClients.size();
    }

    public boolean isRunning() {
        return isRunning;
    }

    @Override
    public synchronized void close() {
        if (!isRunning && udpServerSocket == null) {
            return;
        }

        isRunning = false;

        if (udpServerSocket != null && !udpServerSocket.isClosed()) {
            udpServerSocket.close();
        }
        udpServerSocket = null;

        if (udpReceiverThread != null) {
            udpReceiverThread.interrupt();
            udpReceiverThread = null;
        }

        registeredStudentClients.clear();
        registeredManagementClients.clear();
        System.out.println("UDP Notification Server stopped.");
    }

    private static final class ClientEndpoint {
        private final InetAddress clientAddress;
        private final int clientPort;

        private ClientEndpoint(InetAddress clientAddress, int clientPort) {
            this.clientAddress = clientAddress;
            this.clientPort = clientPort;
        }

        @Override
        public boolean equals(Object obj) {
            if (!(obj instanceof ClientEndpoint)) {
                return false;
            }
            ClientEndpoint other = (ClientEndpoint) obj;
            return clientAddress.equals(other.clientAddress) && clientPort == other.clientPort;
        }

        @Override
        public int hashCode() {
            return 31 * clientAddress.hashCode() + clientPort;
        }

        @Override
        public String toString() {
            return clientAddress.getHostAddress() + ":" + clientPort;
        }
    }
}