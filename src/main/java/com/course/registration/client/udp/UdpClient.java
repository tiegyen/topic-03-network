
package com.course.registration.client.udp;

import java.io.IOException;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;

/**
 * UDP listener running on Student Client.
 *
 * Call start(studentId, callback) after Student login succeeds.
 *
 * Responsible for:
 * - Registering Student UDP endpoint with UDP Server.
 * - Receiving course notifications.
 * - Forwarding notifications to Student Client.
 */
public class UdpClient implements AutoCloseable {

    private final String serverHost;
    private final int serverPort;
    private final int listenPort;

    private DatagramSocket socket;

    private volatile boolean running;

    private Thread listenerThread;

    // ================= CONSTRUCTOR =================

    public UdpClient() {
        this("127.0.0.1", 5001, 0);
    }

    public UdpClient(
            String serverHost,
            int serverPort,
            int listenPort
    ) {

        // TODO 1:
        // Configure UDP Server address and port.
        // listenPort = 0 allows the operating system
        // to automatically select an available local port.

        this.serverHost = serverHost;
        this.serverPort = serverPort;
        this.listenPort = listenPort;
    }

    // ================= START UDP CLIENT =================

    public void start(
            int studentId,
            Consumer<String> onNotification
    ) throws IOException {

        // TODO 2:
        // Prevent starting multiple UDP listener threads.
        // Create DatagramSocket to listen for server notifications.

        if (running) {
            return;
        }

        socket = new DatagramSocket(listenPort);

        running = true;

        // TODO 3:
        // Register this Student Client with UDP Server.
        //
        // Message format:
        // REGISTER|studentId
        //
        // Server records the sender's IP address and UDP port.

        byte[] registration = (
                "REGISTER|" + studentId
        ).getBytes(StandardCharsets.UTF_8);

        InetAddress serverAddress =
                InetAddress.getByName(serverHost);

        DatagramPacket registrationPacket =
                new DatagramPacket(
                        registration,
                        registration.length,
                        serverAddress,
                        serverPort
                );

        socket.send(registrationPacket);

        // TODO 4:
        // Start a dedicated listener thread.
        // Keep receiving UDP notifications while running = true.

        listenerThread = new Thread(() -> {

            byte[] buffer = new byte[2048];

            while (running) {

                try {

                    DatagramPacket packet =
                            new DatagramPacket(buffer, buffer.length);

                    socket.receive(packet);

                    String message = new String(
                            packet.getData(),
                            packet.getOffset(),
                            packet.getLength(),
                            StandardCharsets.UTF_8
                    );

                    // TODO 5:
                    // Forward received notification to the callback.
                    //
                    // Expected message format:
                    // COURSE_OPENED|sectionId|sectionCode|courseName
                    //
                    // The callback should handle the notification
                    // and update the Student UI if necessary.

                    if (onNotification != null) {
                        onNotification.accept(message);
                    }

                } catch (SocketException e) {

                    // SocketException occurs normally when close()
                    // closes the socket to stop the listener.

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

        }, "student-udp-listener");

        listenerThread.setDaemon(true);
        listenerThread.start();
    }

    // ================= CONNECTION INFORMATION =================

    public boolean isRunning() {

        // TODO 6:
        // Check whether UDP listener is active.

        return running
                && socket != null
                && !socket.isClosed();
    }

    public int getLocalPort() {

        // TODO 7:
        // Return the local UDP port assigned to this client.
        // Useful for debugging multiple Student Clients.

        if (socket == null || socket.isClosed()) {
            return -1;
        }

        return socket.getLocalPort();
    }

    // ================= SHUTDOWN =================

    @Override
    public void close() {

        // TODO 8:
        // Stop listener thread and release DatagramSocket.
        //
        // Closing the socket unblocks socket.receive().

        running = false;

        if (socket != null && !socket.isClosed()) {
            socket.close();
        }

        if (listenerThread != null) {
            listenerThread.interrupt();
        }
    }
}
