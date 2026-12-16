package com.dealabs.landchat.models;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "messages")
public class Message {

    public static final String TYPE_TEXT = "message";
    public static final String TYPE_IMAGE = "image";
    public static final String TYPE_VOICE = "voice";
    public static final String TYPE_FILE = "file";
    public static final String TYPE_STICKER = "sticker";
    public static final String TYPE_SYSTEM = "system";
    public static final String TYPE_PRIVATE = "private_message";

    public static final int STATUS_SENDING = 0;
    public static final int STATUS_SENT = 1;
    public static final int STATUS_DELIVERED = 2;
    public static final int STATUS_SEEN = 3;

    @PrimaryKey
    @NonNull
    public String messageId;

    public String roomId;
    public String senderId;
    public String senderName;
    public String senderAvatarEmoji;
    public String senderAvatarColor;
    public String targetUserId; // non-null for 1-on-1 private chats
    public String type;         // message, image, voice, file, sticker, system, private_message
    public String content;
    public String mediaBase64;
    public String fileName;
    public long fileSizeBytes;
    public long voiceDurationMs;
    public long timestamp;

    // Reply metadata
    public String replyToId;
    public String replyToSender;
    public String replyToContent;

    // State flags
    public boolean isMine;
    public boolean edited;
    public boolean deletedForEveryone;
    public boolean deletedForMe;
    public boolean pinned;
    public int status;

    // Serialized JSON array of Reaction objects
    public String reactionsJson;

    public Message() {
        this.messageId = "";
        this.reactionsJson = "[]";
    }
}
