package com.course.registration.server.udp;

import java.io.IOException;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * UDP notification module chạy cùng tiến trình ServerMain.
 * Student gửi REGISTER|studentId từ UDP port đang listen; server ghi nhận IP/port.
 */
public class UDPServer implements AutoCloseable {
    private final int port;
    private final Set<ClientEndpoint> studentClients = ConcurrentHashMap.newKeySet();

    private DatagramSocket socket;
    private volatile boolean running;
    private Thread receiverThread;

    public UDPServer() {
        this(5001);
    }

    public UDPServer(int port) {
        this.port = port;
    }

    public void start() throws SocketException {
        if (running) return;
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
                String message = new String(packet.getData(), packet.getOffset(),
                        packet.getLength(), StandardCharsets.UTF_8);

                if (message.startsWith("REGISTER|")) {
                    ClientEndpoint endpoint = new ClientEndpoint(
                            packet.getAddress(), packet.getPort());
                    studentClients.add(endpoint);
                    System.out.println("Registered Student UDP endpoint: " + endpoint);
                }
            } catch (SocketException e) {
                if (running) e.printStackTrace();
                break;
            } catch (IOException e) {
                if (running) e.printStackTrace();
            }
        }
    }

    /**
     * Gọi hàm này sau khi TCP Server xử lý OPEN_SECTION thành công.
     */
    public void broadcastCourseOpened(int sectionId, String sectionCode, String courseName) {
        String message = "COURSE_OPENED|" + sectionId + "|" + sectionCode + "|" + courseName;
        byte[] bytes = message.getBytes(StandardCharsets.UTF_8);

        for (ClientEndpoint endpoint : studentClients) {
            try {
                DatagramPacket packet = new DatagramPacket(
                        bytes, bytes.length, endpoint.address, endpoint.port);
                socket.send(packet);
            } catch (IOException e) {
                System.err.println("Cannot send UDP notification to " + endpoint + ": " + e.getMessage());
            }
        }
    }

    @Override
    public void close() {
        running = false;
        if (socket != null) socket.close();
        if (receiverThread != null) receiverThread.interrupt();
        studentClients.clear();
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
            if (!(obj instanceof ClientEndpoint)) return false;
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
