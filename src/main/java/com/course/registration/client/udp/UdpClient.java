package com.course.registration.client.udp;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;

/**
 * UDP listener running on Student Client.
 * Call start(studentId, callback) after Student login succeeds.
 */
public class UdpClient implements AutoCloseable {

    private final String serverHost;
    private final int serverPort;
    private final int listenPort;

    private DatagramSocket socket;
    private volatile boolean running;
    private Thread listenerThread;
    private int currentStudentId = -1;

    // ================= CONSTRUCTOR =================

    public UdpClient() {
        this("127.0.0.1", 5001, 0);
    }

    public UdpClient(String serverHost, int serverPort, int listenPort) {
        this.serverHost = serverHost;
        this.serverPort = serverPort;
        this.listenPort = listenPort;
    }

    // ================= START UDP CLIENT =================

    public synchronized void start(int studentId, Consumer<String> onNotification) throws IOException {
        if (running) {
            return;
        }

        try {
            socket = new DatagramSocket(listenPort);
            currentStudentId = studentId;
            running = true;

            sendToServer("REGISTER|" + studentId);
        } catch (IOException e) {
            running = false;
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
            socket = null;
            throw e;
        }

        listenerThread = new Thread(() -> {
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

                    if (onNotification != null && !message.isEmpty()) {
                        onNotification.accept(message);
                    }

                } catch (SocketException e) {
                    if (running) {
                        System.err.println("UDP Client socket error: " + e.getMessage());
                    }
                    break;
                } catch (IOException e) {
                    if (running) {
                        System.err.println("UDP Client receive error: " + e.getMessage());
                    }
                }
            }
        }, "student-udp-listener");

        listenerThread.setDaemon(true);
        listenerThread.start();
    }

    private void sendToServer(String payload) throws IOException {
        if (socket == null || socket.isClosed()) {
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
        socket.send(packet);
    }

    // ================= CONNECTION INFORMATION =================

    public boolean isRunning() {
        return running && socket != null && !socket.isClosed();
    }

    public int getLocalPort() {
        if (socket == null || socket.isClosed()) {
            return -1;
        }
        return socket.getLocalPort();
    }

    // ================= SHUTDOWN =================

    @Override
    public synchronized void close() {
        if (!running && socket == null) {
            return;
        }

        running = false;

        if (socket != null && !socket.isClosed()) {
            if (currentStudentId >= 0) {
                try {
                    sendToServer("UNREGISTER|" + currentStudentId);
                } catch (IOException ignored) {

                }
            }
            socket.close();
        }
        socket = null;
        currentStudentId = -1;

        if (listenerThread != null) {
            listenerThread.interrupt();
        }
    }
}