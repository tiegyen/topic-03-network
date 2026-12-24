
package com.course.registration.server.udp;

import java.io.IOException;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * UDP notification module running together with ServerMain.
 *
 * Student Client sends REGISTER|studentId from its UDP listening port.
 * Server records the student's IP address and UDP port.
 *
 * TODO:
 * Complete UDP notification integration with TCP Server.
 */
public class UDPServer implements AutoCloseable {

    private final int port;

    // Store registered Student Client endpoints.
    // ConcurrentHashMap.newKeySet() supports concurrent access.
    private final Set<ClientEndpoint> studentClients =
            ConcurrentHashMap.newKeySet();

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

    public void start() throws SocketException {

        // TODO 1:
        // Prevent starting the UDP Server multiple times.
        // Bind DatagramSocket to the configured UDP port.

        if (running) {
            return;
        }

        socket = new DatagramSocket(port);

        running = true;

        // TODO 2:
        // Start a dedicated thread to receive UDP packets.
        // Do not block the TCP Server's main thread.

        receiverThread = new Thread(
                this::receiveLoop,
                "udp-notification-server"
        );

        receiverThread.setDaemon(true);
        receiverThread.start();

        System.out.println(
                "UDP Notification Server listening on port " + port
        );
    }

    // ================= RECEIVE LOOP =================

    private void receiveLoop() {

        byte[] buffer = new byte[2048];

        while (running) {

            try {

                // TODO 3:
                // Receive UDP packets from Student Clients.
                // Extract the actual packet length, not the entire buffer.

                DatagramPacket packet =
                        new DatagramPacket(buffer, buffer.length);

                socket.receive(packet);

                String message = new String(
                        packet.getData(),
                        packet.getOffset(),
                        packet.getLength(),
                        StandardCharsets.UTF_8
                );

                // TODO 4:
                // Handle student registration messages.
                //
                // Expected format:
                // REGISTER|studentId
                //
                // Extract studentId and register the client's
                // IP address and UDP source port.
                //
                // IMPORTANT:
                // Current implementation only records the endpoint.
                // It does not authenticate studentId.

                if (message.startsWith("REGISTER|")) {

                    ClientEndpoint endpoint = new ClientEndpoint(
                            packet.getAddress(),
                            packet.getPort()
                    );

                    studentClients.add(endpoint);

                    System.out.println(
                            "Registered Student UDP endpoint: " + endpoint
                    );
                }

                // TODO 5:
                // If additional UDP message types are introduced,
                // handle them here.
                //
                // Example:
                // UNREGISTER|studentId

            } catch (SocketException e) {

                if (running) {
                    e.printStackTrace();
                }

                break;

            } catch (IOException e) {

                if (running) {
                    e.printStackTrace();
                }
            }
        }
    }

    // ================= BROADCAST NOTIFICATION =================

    /**
     * Call this method after TCP Server successfully processes
     * OPEN_SECTION.
     */
    public void broadcastCourseOpened(
            int sectionId,
            String sectionCode,
            String courseName
    ) {

        // TODO 6:
        // Build a notification message using the agreed UDP protocol.
        //
        // Current message format:
        // COURSE_OPENED|sectionId|sectionCode|courseName
        //
        // Student UdpClient must parse the same format.

        String message =
                "COURSE_OPENED|"
                        + sectionId + "|"
                        + sectionCode + "|"
                        + courseName;

        byte[] bytes = message.getBytes(StandardCharsets.UTF_8);

        // TODO 7:
        // Send the notification to every registered Student endpoint.
        //
        // UDP does not guarantee delivery.
        // Do not assume that a successful send means the Student
        // Client has received or displayed the notification.

        if (socket == null || socket.isClosed()) {
            System.err.println("UDP Server is not running.");
            return;
        }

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

                System.err.println(
                        "Cannot send UDP notification to "
                                + endpoint + ": " + e.getMessage()
                );
            }
        }
    }

    // ================= CLIENT MANAGEMENT =================

    public int getRegisteredClientCount() {

        // TODO 8:
        // Use this method for monitoring the number of
        // registered Student UDP endpoints.

        return studentClients.size();
    }

    // TODO 9:
    // Consider implementing unregisterStudent() or endpoint cleanup.
    //
    // Current implementation does not remove offline clients.
    // UDP Server cannot automatically know whether a client
    // has disconnected just because it stops listening.
    //
    // Possible future approaches:
    // - UNREGISTER message when Student logs out.
    // - Heartbeat mechanism.
    // - Expiration time for inactive endpoints.

    // ================= SHUTDOWN =================

    @Override
    public void close() {

        // TODO 10:
        // Stop the receive loop and release UDP resources
        // when ServerMain shuts down.

        running = false;

        if (socket != null) {
            socket.close();
        }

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

            return address.equals(other.address)
                    && port == other.port;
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
