package com.course.registration.client.udp;

import java.io.IOException;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.util.function.Consumer;
import com.course.registration.common.config.NetworkConfig;
import java.net.DatagramPacket;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;
import com.course.registration.common.protocol.UdpMessage;
import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;

public class ManagementUdpClient implements AutoCloseable {
    private DatagramSocket udpSocket;
    private Thread udpListenerThread;
    private volatile boolean isRunning;
    private int currentManagementId = -1;
    private final Gson gson = new Gson();

    public synchronized void start(int managementId,
            Consumer<UdpMessage> onNotification) throws IOException {

        if (isRunning) {
            return;
        }

        udpSocket = new DatagramSocket(0);
        this.currentManagementId = managementId;
        isRunning = true;

        try {
            sendToServer(new UdpMessage(
                    "REGISTER_MANAGEMENT",
                    managementId,
                    null,
                    0,
                    null,
                    null));
        } catch (IOException e) {
            isRunning = false;
            udpSocket.close();
            udpSocket = null;
            this.currentManagementId = -1;
            throw e;
        }

        DatagramSocket udpListeningSocket = udpSocket;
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
                        System.err.println("Invalid Management UDP notification: "
                                + e.getMessage());
                    }

                } catch (SocketException e) {
                    if (isRunning) {
                        System.err.println("Management UDP socket error: " + e.getMessage());
                    }
                    break;
                } catch (IOException e) {
                    if (isRunning) {
                        System.err.println("Management UDP receive error: " + e.getMessage());
                    }
                    break;
                }
            }
        }, "management-udp-listener");

        udpListenerThread.setDaemon(true);
        udpListenerThread.start();

        System.out.println("Management UDP listener started on port: " + udpListeningSocket.getLocalPort());
    }

    private void sendToServer(UdpMessage message) throws IOException {
        if (udpSocket == null || udpSocket.isClosed()) {
            throw new IOException("Management UDP socket is not available.");
        }

        String messageJson = gson.toJson(message);
        byte[] messageBytes = messageJson.getBytes(StandardCharsets.UTF_8);

        InetAddress serverAddress = InetAddress.getByName(NetworkConfig.SERVER_HOST);

        DatagramPacket sendPacket = new DatagramPacket(
                messageBytes,
                messageBytes.length,
                serverAddress,
                NetworkConfig.UDP_PORT);

        udpSocket.send(sendPacket);
    }

    public boolean isRunning() {
        return isRunning && udpSocket != null && !udpSocket.isClosed();
    }

    @Override
    public synchronized void close() {
        if (!isRunning && udpSocket == null) {
            return;
        }

        isRunning = false;

        if (udpSocket != null && !udpSocket.isClosed()) {
            try {
                if (currentManagementId > 0) {
                    sendToServer(new UdpMessage(
                            "UNREGISTER_MANAGEMENT",
                            currentManagementId,
                            null,
                            0,
                            null,
                            null));
                }
            } catch (IOException e) {
                System.err.println("Cannot unregister Management UDP endpoint: " + e.getMessage());
            }

            udpSocket.close();
        }

        udpSocket = null;
        currentManagementId = -1;

        if (udpListenerThread != null) {
            udpListenerThread.interrupt();
            udpListenerThread = null;
        }
    }
}
