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

    private final int port;
    private final Set<ClientEndpoint> studentClients = ConcurrentHashMap.newKeySet();
    // endpoint for management
    private final Set<ClientEndpoint> managementClients = ConcurrentHashMap.newKeySet();

    private DatagramSocket socket;
    private volatile boolean running;
    private Thread receiverThread;
    private final Gson gson = new Gson();

    public UDPServer() {
        this(NetworkConfig.UDP_PORT);
    }

    public UDPServer(int port) {
        this.port = port;
    }

    public synchronized void start() throws SocketException {
        if (running) {
            return;
        }

        socket = new DatagramSocket(port);
        running = true;

        receiverThread = new Thread(this::receiveLoop, "udp-notification-server");
        receiverThread.setDaemon(true);
        receiverThread.start();

        System.out.println("UDP Notification Server listening on port " + port);
    }

    private void receiveLoop() {
        byte[] buffer = new byte[2048];

        while (running) {
            try {
                DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                socket.receive(packet);

                String json = new String(
                        packet.getData(),
                        packet.getOffset(),
                        packet.getLength(),
                        StandardCharsets.UTF_8);

                try {
                    UdpMessage message = gson.fromJson(json, UdpMessage.class);

                    if (message == null || message.getType() == null) {
                        continue;
                    }

                    ClientEndpoint endpoint = new ClientEndpoint(
                            packet.getAddress(),
                            packet.getPort());

                    switch (message.getType()) {
                        case "REGISTER":
                            studentClients.add(endpoint);
                            System.out.println("Registered Student UDP endpoint: "
                                    + endpoint + " (Total: " + studentClients.size() + ")");
                            break;

                        case "UNREGISTER":
                            if (studentClients.remove(endpoint)) {
                                System.out.println("Unregistered Student UDP endpoint: "
                                        + endpoint + " (Total: " + studentClients.size() + ")");
                            }
                            break;

                        case "REGISTER_MANAGEMENT":
                            managementClients.add(endpoint);
                            System.out.println("Registered Management UDP endpoint: "
                                    + endpoint + " (Total: " + managementClients.size() + ")");
                            break;

                        case "UNREGISTER_MANAGEMENT":
                            if (managementClients.remove(endpoint)) {
                                System.out.println("Unregistered Management UDP endpoint: "
                                        + endpoint + " (Total: " + managementClients.size() + ")");
                            }
                            break;

                        default:
                            System.out.println("Unknown UDP message type: " + message.getType());
                            break;
                    }

                } catch (JsonSyntaxException e) {
                    System.err.println("Invalid UDP message: " + e.getMessage());
                }

            } catch (SocketException e) {
                if (running) {
                    System.err.println("UDP Socket error: " + e.getMessage());
                }
                break;
            } catch (IOException e) {
                if (running) {
                    System.err.println("UDP Receive error: " + e.getMessage());
                }
            }
        }
    }

    public void broadcastCourseOpened(int sectionId, String sectionCode, String courseName) {
        if (socket == null || socket.isClosed()) {
            System.err.println("UDP Server is not running.");
            return;
        }

        UdpMessage message = new UdpMessage(
                "COURSE_OPENED",
                0,
                null,
                sectionId,
                sectionCode,
                courseName);

        String json = gson.toJson(message);
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);

        for (ClientEndpoint endpoint : studentClients) {
            try {
                DatagramPacket packet = new DatagramPacket(
                        bytes,
                        bytes.length,
                        endpoint.address,
                        endpoint.port);

                socket.send(packet);
                System.out.println(
                        "[UDP] Sending COURSE_OPENED: Section ID = "
                                + sectionId + ", Section Code = " + sectionCode);
            } catch (IOException e) {
                System.err.println("Cannot send UDP notification to "
                        + endpoint + ": " + e.getMessage());
            }
        }
    }

    public void broadcastStudentRegistered(int studentId, String studentName, int sectionId, String sectionCode,
            String courseName) {
        if (socket == null || socket.isClosed()) {
            System.err.println("UDP Server is not running.");
            return;
        }

        UdpMessage message = new UdpMessage(
                "STUDENT_REGISTERED",
                studentId,
                studentName,
                sectionId,
                sectionCode,
                courseName);

        String json = gson.toJson(message);
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);

        for (ClientEndpoint endpoint : managementClients) {
            try {
                DatagramPacket packet = new DatagramPacket(bytes, bytes.length, endpoint.address, endpoint.port);
                socket.send(packet);
                System.out.println(
                        "[UDP] Sending STUDENT_REGISTERED: Student ID = "
                                + studentId + ", Section ID = " + sectionId);
            } catch (IOException e) {
                System.err.println("Cannot send registration notification to " + endpoint + ": " + e.getMessage());
            }
        }

    }

    public void broadcastStudentCancelled(int studentId, String studentName, int sectionId, String sectionCode,
            String courseName) {
        if (socket == null || socket.isClosed()) {
            System.err.println("UDP Server is not running.");
            return;
        }

        UdpMessage message = new UdpMessage(
                "STUDENT_CANCELLED",
                studentId,
                studentName,
                sectionId,
                sectionCode,
                courseName);

        String json = gson.toJson(message);
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);

        for (ClientEndpoint endpoint : managementClients) {
            try {
                DatagramPacket packet = new DatagramPacket(bytes, bytes.length, endpoint.address, endpoint.port);
                socket.send(packet);
                System.out.println(
                        "[UDP] Sending STUDENT_CANCELLED: Student ID = " + studentId + ", Section ID = " + sectionId);
            } catch (IOException e) {
                System.err.println("Cannot send cancellation notification to " + endpoint + ": " + e.getMessage());
            }
        }

    }

    public int getRegisteredManagementCount() {
        return managementClients.size();
    }

    public int getRegisteredClientCount() {
        return studentClients.size();
    }

    public boolean isRunning() {
        return running;
    }

    @Override
    public synchronized void close() {
        if (!running && socket == null) {
            return;
        }

        running = false;

        if (socket != null && !socket.isClosed()) {
            socket.close();
        }
        socket = null;

        if (receiverThread != null) {
            receiverThread.interrupt();
        }

        studentClients.clear();
        managementClients.clear();
        System.out.println("UDP Notification Server stopped.");
    }

    private static final class ClientEndpoint {
        private final InetAddress address;
        private final int port;

        private ClientEndpoint(InetAddress address, int port) {
            this.address = address;
            this.port = port;
        }

        @Override
        public boolean equals(Object obj) {
            if (!(obj instanceof ClientEndpoint)) {
                return false;
            }
            ClientEndpoint other = (ClientEndpoint) obj;
            return address.equals(other.address) && port == other.port;
        }

        @Override
        public int hashCode() {
            return 31 * address.hashCode() + port;
        }

        @Override
        public String toString() {
            return address.getHostAddress() + ":" + port;
        }
    }
}