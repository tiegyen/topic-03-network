package com.course.registration.client.udp;

import java.io.IOException;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.util.function.Consumer;
import com.course.registration.common.config.NetworkConfig;
import java.net.DatagramPacket;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;

public class ManagementUdpClient implements AutoCloseable 
{
    private DatagramSocket socket;
    private Thread listenerThread;
    private volatile boolean running;
    private int managementId = -1;
    
    public synchronized void start(int managementId,
        Consumer<String> onNotification
    ) throws IOException {

        if (running)
        {
            return;
        }

        socket = new DatagramSocket(0);
        this.managementId = managementId;
        running = true;

        try 
        {
            sendToServer("REGISTER_MANAGEMENT|" + managementId);
        }
        catch (IOException e)
        {
            running = false;
            socket.close();
            socket = null;
            this.managementId = -1;
            throw e;
        }
        
        DatagramSocket listeningSocket = socket;
        listenerThread = new Thread(() -> {
            byte[] buffer = new byte[2048];
            while (running) 
            {
                try 
                {
                    DatagramPacket packet = new DatagramPacket(buffer, buffer.length);

                    listeningSocket.receive(packet);
                    String message = new String(packet.getData(),
                packet.getOffset(), packet.getLength(),StandardCharsets.UTF_8).trim();
                if (onNotification != null && !message.isEmpty())
                    {
                        onNotification.accept(message);
                    } 
                }
                catch (SocketException e)
                {
                    if (running)
                    {
                        System.err.println("Management UDP socket error: " + e.getMessage());
                    }
                    break;
                }
                catch (IOException e)
                {
                    if (running)
                    {
                        System.err.println("Management UDP receive error: " + e.getMessage());
                    }
                    break;
                }
            }
        }, "management-udp-listener");

        listenerThread.setDaemon(true);
        listenerThread.start();

        System.out.println("Management UDP listener started on port: " + socket.getLocalPort());
    }

    private void sendToServer(String message) throws IOException
    {
        if (socket == null || socket.isClosed())
        {
            throw new IOException("Management UDP socket is not available.");
        }

        byte[] data = message.getBytes(StandardCharsets.UTF_8);

        InetAddress address = InetAddress.getByName(NetworkConfig.SERVER_HOST);

        DatagramPacket packet = new DatagramPacket(data, data.length, address, NetworkConfig.UDP_PORT);

        socket.send(packet);
    }

    public boolean isRunning()
    {
        return running && socket != null && !socket.isClosed();
    }

    @Override
    public synchronized void close() 
    {
        if (!running && socket == null)
        {
            return;
        }

        running = false;

        if (socket != null && !socket.isClosed())
        {
            try 
            {
                if (managementId > 0)
                {
                    sendToServer("UNREGISTER_MANAGEMENT|" + managementId);
                }
            }
            catch (IOException e)
            {
                System.err.println("Cannot unregister Management UDP endpoint: " + e.getMessage());
            }

            socket.close();
        }

        socket = null;
        managementId = -1;

        if (listenerThread != null)
        {
            listenerThread.interrupt();
            listenerThread = null;
        }
    }
}
