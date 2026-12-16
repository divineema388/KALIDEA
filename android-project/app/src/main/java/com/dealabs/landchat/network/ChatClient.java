package com.dealabs.landchat.network;

import com.dealabs.landchat.models.User;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ChatClient {

    private final String hostIp;
    private final int port;
    private final String password;
    private final User localUser;

    private Socket socket;
    private BufferedWriter writer;
    private volatile boolean active = false;
    private volatile boolean connected = false;
    private final ExecutorService executor = Executors.newCachedThreadPool();
    private ClientListener listener;

    public interface ClientListener {
        void onConnecting();
        void onConnected(String roomId, String roomName);
        void onAuthFailed(String reason);
        void onPacketReceived(MessageProtocol.Packet packet);
        void onDisconnected();
    }

    public ChatClient(String hostIp, int port, String password, User localUser) {
        this.hostIp = hostIp;
        this.port = port;
        this.password = password == null ? "" : password;
        this.localUser = localUser;
    }

    public void setListener(ClientListener listener) {
        this.listener = listener;
    }

    public void connect() {
        if (active) return;
        active = true;
        executor.execute(this::connectLoop);
    }

    private void connectLoop() {
        int backoffMs = 1500;
        while (active) {
            try {
                if (listener != null) listener.onConnecting();
                socket = new Socket();
                socket.connect(new InetSocketAddress(hostIp, port), 5000);
                writer = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
                BufferedReader reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                connected = true;
                backoffMs = 1500;

                // Send join handshake packet
                MessageProtocol.Packet join = new MessageProtocol.Packet();
                join.type = MessageProtocol.TYPE_JOIN;
                join.sender = localUser.userId;
                join.senderName = localUser.displayName;
                join.avatarColor = localUser.avatarColor;
                join.avatarEmoji = localUser.avatarEmoji;
                join.about = localUser.about;
                join.password = password;
                join.time = System.currentTimeMillis();
                sendPacket(join);

                String line;
                while (active && (line = reader.readLine()) != null) {
                    MessageProtocol.Packet packet = MessageProtocol.fromJson(line);
                    if (packet == null) continue;

                    if (MessageProtocol.TYPE_AUTH_OK.equals(packet.type)) {
                        if (listener != null) listener.onConnected(packet.roomId, packet.roomName);
                    } else if (MessageProtocol.TYPE_AUTH_FAIL.equals(packet.type)) {
                        active = false;
                        if (listener != null) listener.onAuthFailed(packet.content);
                        break;
                    } else {
                        if (listener != null) listener.onPacketReceived(packet);
                    }
                }
            } catch (IOException e) {
                connected = false;
                if (listener != null) listener.onDisconnected();
            } finally {
                closeSocketOnly();
            }

            if (active) {
                try {
                    Thread.sleep(backoffMs);
                    backoffMs = Math.min(backoffMs * 2, 10000);
                } catch (InterruptedException ignored) {
                    break;
                }
            }
        }
    }

    public void sendPacket(MessageProtocol.Packet packet) {
        executor.execute(() -> {
            if (!connected || writer == null) return;
            try {
                synchronized (this) {
                    writer.write(MessageProtocol.toJson(packet));
                    writer.newLine();
                    writer.flush();
                }
            } catch (IOException ignored) {}
        });
    }

    public boolean isConnected() {
        return connected;
    }

    public void disconnect() {
        active = false;
        connected = false;
        closeSocketOnly();
    }

    private void closeSocketOnly() {
        try {
            if (socket != null) socket.close();
        } catch (IOException ignored) {}
    }
}
