package com.course.registration.server.udp;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * UDP notification module running together with ServerMain.
 * Student Client sends REGISTER|studentId or UNREGISTER|studentId
 * from its UDP listening port.
 */
public class UDPServer implements AutoCloseable {

    private final int port;
    private final Set<ClientEndpoint> studentClients = ConcurrentHashMap.newKeySet();

    private DatagramSocket socket;
    private volatile boolean running;
    private Thread receiverThread;

    // ================= CONSTRUCTOR =================

    public UDPServer() {
        this(5001);
    }

    public UDPServer(int port) {
        this.port = port;
    }

    // ================= START UDP SERVER =================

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

    // ================= RECEIVE LOOP =================

    private void receiveLoop() {
        byte[] buffer = new byte[2048];

        while (running) {
            try {
                DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                socket.receive(packet);

                String message = new String(
                        packet.getData(),
                        packet.getOffset(),
                        packet.getLength(),
                        StandardCharsets.UTF_8
                ).trim();

                ClientEndpoint endpoint = new ClientEndpoint(
                        packet.getAddress(),
                        packet.getPort()
                );

                if (message.startsWith("REGISTER|")) {
                    studentClients.add(endpoint);
                    System.out.println("Registered Student UDP endpoint: " + endpoint
                            + " (Total: " + studentClients.size() + ")");
                } else if (message.startsWith("UNREGISTER|")) {
                    if (studentClients.remove(endpoint)) {
                        System.out.println("Unregistered Student UDP endpoint: " + endpoint
                                + " (Total: " + studentClients.size() + ")");
                    }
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

    // ================= BROADCAST NOTIFICATION =================

    /**
     * Call this method after TCP Server successfully processes OPEN_SECTION.
     * Format: COURSE_OPENED|sectionId|sectionCode|courseName
     */
    public void broadcastCourseOpened(int sectionId, String sectionCode, String courseName) {
        if (socket == null || socket.isClosed()) {
            System.err.println("UDP Server is not running.");
            return;
        }

        String safeSectionCode = sectionCode == null ? "" : sectionCode;
        String safeCourseName = courseName == null ? "" : courseName;

        String message = "COURSE_OPENED|" + sectionId + "|" + safeSectionCode + "|" + safeCourseName;
        byte[] bytes = message.getBytes(StandardCharsets.UTF_8);

        for (ClientEndpoint endpoint : studentClients) {
            try {
                DatagramPacket packet = new DatagramPacket(
                        bytes,
                        bytes.length,
                        endpoint.address,
                        endpoint.port
                );
                socket.send(packet);
            } catch (IOException e) {
                System.err.println("Cannot send UDP notification to "
                        + endpoint + ": " + e.getMessage());
            }
        }
    }

    // ================= CLIENT MANAGEMENT =================

    public int getRegisteredClientCount() {
        return studentClients.size();
    }

    public boolean isRunning() {
        return running;
    }

    // ================= SHUTDOWN =================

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
        System.out.println("UDP Notification Server stopped.");
    }

    // ================= CLIENT ENDPOINT =================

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