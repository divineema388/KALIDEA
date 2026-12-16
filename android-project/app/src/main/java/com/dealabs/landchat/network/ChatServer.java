package com.dealabs.landchat.network;

import android.util.Log;

import com.dealabs.landchat.models.User;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ChatServer {

    private static final String TAG = "ChatServer";
    public static final int DEFAULT_PORT = 5000;
    public static final int DISCOVERY_PORT = 5001;

    private final int port;
    private final String roomId;
    private final String roomName;
    private final String roomCode;
    private final String password;
    private final User hostUser;

    private ServerSocket serverSocket;
    private DatagramSocket discoverySocket;
    private volatile boolean running = false;

    private final ExecutorService clientPool = Executors.newCachedThreadPool();
    private final Map<String, ClientHandler> clients = new ConcurrentHashMap<>();
    private final Map<String, User> connectedUsers = new ConcurrentHashMap<>();
    private ServerListener listener;

    public interface ServerListener {
        void onServerStarted(int port);
        void onServerStopped();
        void onPacketReceived(MessageProtocol.Packet packet);
        void onUserListChanged(List<User> users);
        void onServerError(String error);
    }

    public ChatServer(int port, String roomId, String roomName, String roomCode, String password, User hostUser) {
        this.port = port;
        this.roomId = roomId;
        this.roomName = roomName;
        this.roomCode = roomCode;
        this.password = password == null ? "" : password;
        this.hostUser = hostUser;
        this.connectedUsers.put(hostUser.userId, hostUser);
    }

    public void setListener(ServerListener listener) {
        this.listener = listener;
    }

    public void start() {
        if (running) return;
        running = true;

        clientPool.execute(() -> {
            try {
                serverSocket = new ServerSocket(port);
                if (listener != null) listener.onServerStarted(port);
                startDiscoveryResponder();

                while (running) {
                    Socket socket = serverSocket.accept();
                    ClientHandler handler = new ClientHandler(socket);
                    clientPool.execute(handler);
                }
            } catch (IOException e) {
                if (running && listener != null) {
                    listener.onServerError("Server error: " + e.getMessage());
                }
            }
        });
    }

    private void startDiscoveryResponder() {
        clientPool.execute(() -> {
            try {
                discoverySocket = new DatagramSocket(DISCOVERY_PORT, InetAddress.getByName("0.0.0.0"));
                discoverySocket.setBroadcast(true);
                byte[] buf = new byte[512];
                while (running) {
                    DatagramPacket packet = new DatagramPacket(buf, buf.length);
                    discoverySocket.receive(packet);
                    String msg = new String(packet.getData(), 0, packet.getLength(), StandardCharsets.UTF_8);
                    if ("DEA_LAN_DISCOVER".equals(msg.trim())) {
                        String payload = "DEA_LAN_HOST|" + roomId + "|" + roomName + "|" + port + "|" + roomCode + "|" + (!password.isEmpty());
                        byte[] resp = payload.getBytes(StandardCharsets.UTF_8);
                        DatagramPacket reply = new DatagramPacket(resp, resp.length, packet.getAddress(), packet.getPort());
                        discoverySocket.send(reply);
                    }
                }
            } catch (IOException e) {
                Log.d(TAG, "Discovery responder closed");
            }
        });
    }

    public void broadcastFromHost(MessageProtocol.Packet packet) {
        if (MessageProtocol.TYPE_PRIVATE_MESSAGE.equals(packet.type)) {
            sendToUser(packet.targetUserId, packet);
        } else {
            broadcastToAllClients(packet, null);
        }
    }

    private void broadcastToAllClients(MessageProtocol.Packet packet, String excludeUserId) {
        String json = MessageProtocol.toJson(packet);
        for (Map.Entry<String, ClientHandler> entry : clients.entrySet()) {
            if (excludeUserId == null || !excludeUserId.equals(entry.getKey())) {
                entry.getValue().sendLine(json);
            }
        }
    }

    private void sendToUser(String targetUserId, MessageProtocol.Packet packet) {
        if (targetUserId == null) return;
        if (targetUserId.equals(hostUser.userId)) {
            if (listener != null) listener.onPacketReceived(packet);
            return;
        }
        ClientHandler target = clients.get(targetUserId);
        if (target != null) {
            target.sendLine(MessageProtocol.toJson(packet));
        }
    }

    private void broadcastUserList() {
        List<User> list = new ArrayList<>(connectedUsers.values());
        MessageProtocol.Packet listPacket = new MessageProtocol.Packet();
        listPacket.type = MessageProtocol.TYPE_USER_LIST;
        listPacket.roomId = roomId;
        listPacket.usersJson = MessageProtocol.serializeUsers(list);
        broadcastToAllClients(listPacket, null);
        if (listener != null) {
            listener.onUserListChanged(list);
        }
    }

    public List<User> getConnectedUsers() {
        return new ArrayList<>(connectedUsers.values());
    }

    public void stop() {
        running = false;
        try {
            if (serverSocket != null) serverSocket.close();
            if (discoverySocket != null) discoverySocket.close();
            for (ClientHandler handler : clients.values()) {
                handler.close();
            }
            clients.clear();
            if (listener != null) listener.onServerStopped();
        } catch (IOException ignored) {}
    }

    private class ClientHandler implements Runnable {
        private final Socket socket;
        private BufferedWriter writer;
        private String clientUserId;

        ClientHandler(Socket socket) {
            this.socket = socket;
        }

        @Override
        public void run() {
            try {
                BufferedReader reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                writer = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));

                String line;
                while (running && (line = reader.readLine()) != null) {
                    MessageProtocol.Packet packet = MessageProtocol.fromJson(line);
                    if (packet == null) continue;

                    if (MessageProtocol.TYPE_JOIN.equals(packet.type)) {
                        if (!password.isEmpty() && !password.equals(packet.password)) {
                            MessageProtocol.Packet fail = new MessageProtocol.Packet();
                            fail.type = MessageProtocol.TYPE_AUTH_FAIL;
                            fail.content = "Invalid room password";
                            sendLine(MessageProtocol.toJson(fail));
                            close();
                            return;
                        }
                        clientUserId = packet.sender;
                        User u = new User(clientUserId, packet.senderName, packet.avatarColor, packet.avatarEmoji, packet.about);
                        u.ipAddress = socket.getInetAddress().getHostAddress();
                        u.online = true;
                        clients.put(clientUserId, this);
                        connectedUsers.put(clientUserId, u);

                        MessageProtocol.Packet ok = new MessageProtocol.Packet();
                        ok.type = MessageProtocol.TYPE_AUTH_OK;
                        ok.roomId = roomId;
                        ok.roomName = roomName;
                        sendLine(MessageProtocol.toJson(ok));

                        broadcastToAllClients(packet, clientUserId);
                        if (listener != null) listener.onPacketReceived(packet);
                        broadcastUserList();
                        continue;
                    }

                    if (MessageProtocol.TYPE_PRIVATE_MESSAGE.equals(packet.type)) {
                        // Private messages routed ONLY to target user
                        sendToUser(packet.targetUserId, packet);
                        continue;
                    }

                    if (MessageProtocol.TYPE_ACK.equals(packet.type)) {
                        sendToUser(packet.targetUserId, packet);
                        continue;
                    }

                    // Broadcast group messages, reactions, edits, deletes, typing, pins, status
                    broadcastToAllClients(packet, clientUserId);
                    if (listener != null) listener.onPacketReceived(packet);
                }
            } catch (IOException e) {
                Log.d(TAG, "Client disconnected: " + clientUserId);
            } finally {
                if (clientUserId != null) {
                    clients.remove(clientUserId);
                    User removed = connectedUsers.remove(clientUserId);
                    if (removed != null) {
                        MessageProtocol.Packet leave = new MessageProtocol.Packet();
                        leave.type = MessageProtocol.TYPE_LEAVE;
                        leave.roomId = roomId;
                        leave.sender = removed.userId;
                        leave.senderName = removed.displayName;
                        leave.time = System.currentTimeMillis();
                        broadcastToAllClients(leave, null);
                        if (listener != null) listener.onPacketReceived(leave);
                        broadcastUserList();
                    }
                }
                close();
            }
        }

        synchronized void sendLine(String json) {
            if (writer == null) return;
            try {
                writer.write(json);
                writer.newLine();
                writer.flush();
            } catch (IOException ignored) {}
        }

        void close() {
            try {
                socket.close();
            } catch (IOException ignored) {}
        }
    }
}
