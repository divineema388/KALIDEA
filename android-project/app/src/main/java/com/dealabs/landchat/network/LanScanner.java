package com.dealabs.landchat.network;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class LanScanner {

    public static class DiscoveredHost {
        public String hostIp;
        public String roomId;
        public String roomName;
        public int port;
        public String roomCode;
        public boolean hasPassword;
    }

    public interface ScanCallback {
        void onHostsFound(List<DiscoveredHost> hosts);
        void onScanError(String error);
    }

    private static final ExecutorService executor = Executors.newSingleThreadExecutor();

    public static void scanForHosts(ScanCallback callback) {
        executor.execute(() -> {
            List<DiscoveredHost> found = new ArrayList<>();
            try (DatagramSocket socket = new DatagramSocket()) {
                socket.setBroadcast(true);
                socket.setSoTimeout(2200);

                byte[] req = "DEA_LAN_DISCOVER".getBytes(StandardCharsets.UTF_8);
                DatagramPacket broadcastPacket = new DatagramPacket(
                        req,
                        req.length,
                        InetAddress.getByName("255.255.255.255"),
                        ChatServer.DISCOVERY_PORT
                );
                socket.send(broadcastPacket);

                // Also probe common Android hotspot gateway IP 192.168.43.1
                DatagramPacket hotspotPacket = new DatagramPacket(
                        req,
                        req.length,
                        InetAddress.getByName("192.168.43.1"),
                        ChatServer.DISCOVERY_PORT
                );
                socket.send(hotspotPacket);

                byte[] buf = new byte[512];
                long end = System.currentTimeMillis() + 2000;
                while (System.currentTimeMillis() < end) {
                    try {
                        DatagramPacket resp = new DatagramPacket(buf, buf.length);
                        socket.receive(resp);
                        String body = new String(resp.getData(), 0, resp.getLength(), StandardCharsets.UTF_8);
                        if (body.startsWith("DEA_LAN_HOST|")) {
                            String[] parts = body.split("\\|");
                            if (parts.length >= 6) {
                                DiscoveredHost host = new DiscoveredHost();
                                host.hostIp = resp.getAddress().getHostAddress();
                                host.roomId = parts[1];
                                host.roomName = parts[2];
                                host.port = Integer.parseInt(parts[3]);
                                host.roomCode = parts[4];
                                host.hasPassword = Boolean.parseBoolean(parts[5]);
                                found.add(host);
                            }
                        }
                    } catch (IOException timeout) {
                        break;
                    }
                }
                callback.onHostsFound(found);
            } catch (Exception e) {
                callback.onScanError(e.getMessage());
            }
        });
    }
}
