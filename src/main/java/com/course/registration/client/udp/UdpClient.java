package com.course.registration.client.udp;

import java.io.IOException;
import java.net.*;
import java.nio.charset.StandardCharsets;

/**
 * UDP listener phía Student Client.
 * Gọi start(studentId, callback) sau khi Student login thành công.
 */
public class UdpClient implements AutoCloseable {
    private final String serverHost;
    private final int serverPort;
    private final int listenPort;

    private DatagramSocket socket;
    private volatile boolean running;
    private Thread listenerThread;

    public UdpClient() {
        this("127.0.0.1", 5001, 0);
    }

    public UdpClient(String serverHost, int serverPort, int listenPort) {
        this.serverHost = serverHost;
        this.serverPort = serverPort;
        this.listenPort = listenPort;
    }

    public void start(int studentId, java.util.function.Consumer<String> onNotification)
            throws IOException {
        if (running) return;

        socket = new DatagramSocket(listenPort);
        running = true;

        byte[] registration = ("REGISTER|" + studentId).getBytes(StandardCharsets.UTF_8);
        InetAddress serverAddress = InetAddress.getByName(serverHost);
        socket.send(new DatagramPacket(registration, registration.length, serverAddress, serverPort));

        listenerThread = new Thread(() -> {
            byte[] buffer = new byte[2048];
            while (running) {
                try {
                    DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                    socket.receive(packet);
                    String message = new String(packet.getData(), packet.getOffset(),
                            packet.getLength(), StandardCharsets.UTF_8);
                    onNotification.accept(message);
                } catch (SocketException e) {
                    if (running) e.printStackTrace();
                    break;
                } catch (IOException e) {
                    if (running) e.printStackTrace();
                }
            }
        }, "student-udp-listener");
        listenerThread.setDaemon(true);
        listenerThread.start();
    }

    @Override
    public void close() {
        running = false;
        if (socket != null) socket.close();
        if (listenerThread != null) listenerThread.interrupt();
    }
}
