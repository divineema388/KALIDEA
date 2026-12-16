package com.dealabs.landchat.network;

import com.dealabs.landchat.models.User;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.List;

public class MessageProtocol {

    public static final String TYPE_MESSAGE = "message";
    public static final String TYPE_JOIN = "join";
    public static final String TYPE_LEAVE = "leave";
    public static final String TYPE_TYPING = "typing";
    public static final String TYPE_IMAGE = "image";
    public static final String TYPE_VOICE = "voice";
    public static final String TYPE_FILE = "file";
    public static final String TYPE_STICKER = "sticker";
    public static final String TYPE_REACTION = "reaction";
    public static final String TYPE_EDIT = "edit";
    public static final String TYPE_DELETE = "delete";
    public static final String TYPE_PIN = "pin";
    public static final String TYPE_PRIVATE_MESSAGE = "private_message";
    public static final String TYPE_USER_LIST = "user_list";
    public static final String TYPE_STATUS = "status";
    public static final String TYPE_ACK = "ack";
    public static final String TYPE_AUTH_OK = "auth_ok";
    public static final String TYPE_AUTH_FAIL = "auth_fail";

    private static final Gson gson = new Gson();

    public static class Packet {
        public String type;
        public String roomId;
        public String roomName;
        public String password;
        public String messageId;
        public String sender;      // sender userId
        public String senderName;
        public String avatarEmoji;
        public String avatarColor;
        public String about;
        public String targetUserId; // used for private_message & ack
        public String content;
        public String mediaBase64;
        public String fileName;
        public long fileSizeBytes;
        public long voiceDurationMs;
        public long time;
        public String replyTo;
        public String replyToSender;
        public String replyToContent;
        public String reactionEmoji;
        public boolean typing;
        public boolean online;
        public boolean pinned;
        public int messageStatus;
        public String usersJson;
    }

    public static String toJson(Packet packet) {
        return gson.toJson(packet);
    }

    public static Packet fromJson(String json) {
        return gson.fromJson(json, Packet.class);
    }

    public static String serializeUsers(List<User> users) {
        return gson.toJson(users);
    }

    public static List<User> deserializeUsers(String json) {
        Type type = new TypeToken<List<User>>() {}.getType();
        return gson.fromJson(json, type);
    }
}
