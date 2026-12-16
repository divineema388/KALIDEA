package com.dealabs.landchat.network;

import android.content.Context;

import com.dealabs.landchat.database.ChatDatabase;
import com.dealabs.landchat.models.ChatRoom;
import com.dealabs.landchat.models.Message;
import com.dealabs.landchat.models.User;
import com.dealabs.landchat.utils.NotificationUtils;
import com.dealabs.landchat.utils.PrefsManager;
import com.dealabs.landchat.utils.ReactionUtils;

import java.util.ArrayList;
import java.util.List;

public class LanSessionManager {

    public interface SessionListener {
        void onConnectionStateChanged(String stateLabel, boolean connected);
        void onUserListUpdated(List<User> users);
        void onTypingChanged(String userId, String userName, boolean typing, boolean isPrivate);
    }

    private static LanSessionManager instance;
    private ChatServer hostServer;
    private ChatClient clientSocket;
    private boolean isHost;
    private String activeRoomId;
    private String activeRoomName;
    private boolean appInForeground = true;
    private final List<User> onlineUsers = new ArrayList<>();
    private SessionListener listener;

    public static synchronized LanSessionManager getInstance() {
        if (instance == null) instance = new LanSessionManager();
        return instance;
    }

    public void setListener(SessionListener listener) {
        this.listener = listener;
    }

    public void setAppInForeground(boolean foreground) {
        this.appInForeground = foreground;
    }

    public boolean isHost() {
        return isHost;
    }

    public String getActiveRoomId() {
        return activeRoomId;
    }

    public String getActiveRoomName() {
        return activeRoomName;
    }

    public List<User> getOnlineUsers() {
        return new ArrayList<>(onlineUsers);
    }

    public void attachHostServer(Context context, ChatServer server, String roomId, String roomName) {
        this.isHost = true;
        this.hostServer = server;
        this.activeRoomId = roomId;
        this.activeRoomName = roomName;

        server.setListener(new ChatServer.ServerListener() {
            @Override
            public void onServerStarted(int port) {
                if (listener != null) listener.onConnectionStateChanged("Connected (Host :" + port + ")", true);
            }

            @Override
            public void onServerStopped() {
                if (listener != null) listener.onConnectionStateChanged("Disconnected", false);
            }

            @Override
            public void onPacketReceived(MessageProtocol.Packet packet) {
                handleIncomingPacket(context, packet);
            }

            @Override
            public void onUserListChanged(List<User> users) {
                onlineUsers.clear();
                onlineUsers.addAll(users);
                persistUsers(context, users);
                if (listener != null) listener.onUserListUpdated(users);
            }

            @Override
            public void onServerError(String error) {
                if (listener != null) listener.onConnectionStateChanged("Waiting for connection...", false);
            }
        });
    }

    public void connectAsClient(Context context, String hostIp, int port, String roomId, String roomName, String password) {
        this.isHost = false;
        this.activeRoomId = roomId;
        this.activeRoomName = roomName;

        PrefsManager prefs = new PrefsManager(context);
        if (clientSocket != null) clientSocket.disconnect();

        clientSocket = new ChatClient(hostIp, port, password, prefs.getLocalUser());
        clientSocket.setListener(new ChatClient.ClientListener() {
            @Override
            public void onConnecting() {
                if (listener != null) listener.onConnectionStateChanged("Waiting for connection...", false);
            }

            @Override
            public void onConnected(String rId, String rName) {
                activeRoomId = rId != null ? rId : roomId;
                activeRoomName = rName != null ? rName : roomName;
                if (listener != null) listener.onConnectionStateChanged("Connected", true);
            }

            @Override
            public void onAuthFailed(String reason) {
                if (listener != null) listener.onConnectionStateChanged("Auth failed: " + reason, false);
            }

            @Override
            public void onPacketReceived(MessageProtocol.Packet packet) {
                handleIncomingPacket(context, packet);
            }

            @Override
            public void onDisconnected() {
                if (listener != null) listener.onConnectionStateChanged("Waiting for connection...", false);
            }
        });
        clientSocket.connect();
    }

    public void sendPacket(MessageProtocol.Packet packet) {
        if (isHost && hostServer != null) {
            hostServer.broadcastFromHost(packet);
        } else if (clientSocket != null) {
            clientSocket.sendPacket(packet);
        }
    }

    public void stopAll() {
        if (hostServer != null) {
            hostServer.stop();
            hostServer = null;
        }
        if (clientSocket != null) {
            clientSocket.disconnect();
            clientSocket = null;
        }
        onlineUsers.clear();
    }

    private void persistUsers(Context context, List<User> users) {
        ChatDatabase db = ChatDatabase.getInstance(context);
        ChatDatabase.dbExecutor.execute(() -> {
            for (User u : users) {
                User existing = db.userDao().getUserById(u.userId);
                if (existing != null) u.blocked = existing.blocked;
                db.userDao().upsert(u);
            }
        });
    }

    private void handleIncomingPacket(Context context, MessageProtocol.Packet p) {
        ChatDatabase db = ChatDatabase.getInstance(context);
        PrefsManager prefs = new PrefsManager(context);
        String myId = prefs.getUserId();

        if (MessageProtocol.TYPE_USER_LIST.equals(p.type) && p.usersJson != null) {
            List<User> list = MessageProtocol.deserializeUsers(p.usersJson);
            if (list != null) {
                onlineUsers.clear();
                onlineUsers.addAll(list);
                persistUsers(context, list);
                if (listener != null) listener.onUserListUpdated(list);
            }
            return;
        }

        if (MessageProtocol.TYPE_TYPING.equals(p.type)) {
            boolean isPrivate = p.targetUserId != null && p.targetUserId.equals(myId);
            if (listener != null) listener.onTypingChanged(p.sender, p.senderName, p.typing, isPrivate);
            return;
        }

        ChatDatabase.dbExecutor.execute(() -> {
            User senderUser = db.userDao().getUserById(p.sender);
            if (senderUser != null && senderUser.blocked) return;

            if (MessageProtocol.TYPE_REACTION.equals(p.type)) {
                Message target = db.messageDao().getById(p.messageId);
                if (target != null) {
                    String updated = ReactionUtils.toggleReaction(target.reactionsJson, p.reactionEmoji, p.sender, p.senderName);
                    db.messageDao().updateReactions(p.messageId, updated);
                }
                return;
            }

            if (MessageProtocol.TYPE_EDIT.equals(p.type)) {
                db.messageDao().editMessage(p.messageId, p.content);
                return;
            }

            if (MessageProtocol.TYPE_DELETE.equals(p.type)) {
                db.messageDao().deleteForEveryone(p.messageId);
                return;
            }

            if (MessageProtocol.TYPE_PIN.equals(p.type)) {
                db.messageDao().setPinned(p.messageId, p.pinned);
                return;
            }

            if (MessageProtocol.TYPE_ACK.equals(p.type)) {
                db.messageDao().updateStatus(p.messageId, p.messageStatus);
                return;
            }

            if (MessageProtocol.TYPE_JOIN.equals(p.type) || MessageProtocol.TYPE_LEAVE.equals(p.type)) {
                Message sys = new Message();
                sys.messageId = "sys_" + p.time + "_" + p.sender;
                sys.roomId = activeRoomId != null ? activeRoomId : "default_room";
                sys.type = Message.TYPE_SYSTEM;
                sys.content = p.senderName + (MessageProtocol.TYPE_JOIN.equals(p.type) ? " joined" : " left");
                sys.timestamp = p.time > 0 ? p.time : System.currentTimeMillis();
                db.messageDao().insert(sys);
                return;
            }

            // Standard message, media, or private message
            Message msg = new Message();
            msg.messageId = p.messageId != null ? p.messageId : "msg_" + System.currentTimeMillis();
            msg.roomId = p.roomId != null ? p.roomId : activeRoomId;
            msg.senderId = p.sender;
            msg.senderName = p.senderName;
            msg.senderAvatarEmoji = p.avatarEmoji;
            msg.senderAvatarColor = p.avatarColor;
            msg.targetUserId = p.targetUserId;
            msg.type = p.type;
            msg.content = p.content;
            msg.mediaBase64 = p.mediaBase64;
            msg.fileName = p.fileName;
            msg.fileSizeBytes = p.fileSizeBytes;
            msg.voiceDurationMs = p.voiceDurationMs;
            msg.timestamp = p.time > 0 ? p.time : System.currentTimeMillis();
            msg.replyToId = p.replyTo;
            msg.replyToSender = p.replyToSender;
            msg.replyToContent = p.replyToContent;
            msg.isMine = myId.equals(p.sender);
            msg.status = Message.STATUS_DELIVERED;
            db.messageDao().insert(msg);

            boolean isPrivate = MessageProtocol.TYPE_PRIVATE_MESSAGE.equals(p.type);
            if (!msg.isMine) {
                // Send delivery/seen ACK back to sender
                MessageProtocol.Packet ack = new MessageProtocol.Packet();
                ack.type = MessageProtocol.TYPE_ACK;
                ack.messageId = msg.messageId;
                ack.targetUserId = msg.senderId;
                ack.messageStatus = appInForeground ? Message.STATUS_SEEN : Message.STATUS_DELIVERED;
                sendPacket(ack);

                if (isPrivate) {
                    db.userDao().incrementUnread(msg.senderId);
                    ChatRoom privRoom = new ChatRoom();
                    privRoom.roomId = "priv_" + msg.senderId;
                    privRoom.roomName = msg.senderName;
                    privRoom.isPrivate = true;
                    privRoom.peerUserId = msg.senderId;
                    privRoom.lastMessage = msg.content;
                    privRoom.lastMessageTime = msg.timestamp;
                    privRoom.unreadCount = 1;
                    db.chatRoomDao().upsert(privRoom);
                } else {
                    db.chatRoomDao().updateLastMessageWithUnread(msg.roomId, msg.senderName + ": " + msg.content, msg.timestamp);
                }

                if (!appInForeground) {
                    NotificationUtils.showMessageNotification(
                            context,
                            isPrivate,
                            msg.roomId,
                            activeRoomName != null ? activeRoomName : "LAN Chat",
                            msg.senderId,
                            msg.senderName,
                            msg.senderAvatarEmoji != null ? msg.senderAvatarEmoji : "💬",
                            msg.content != null ? msg.content : "Sent an attachment",
                            1
                    );
                }
            }
        });
    }
}
