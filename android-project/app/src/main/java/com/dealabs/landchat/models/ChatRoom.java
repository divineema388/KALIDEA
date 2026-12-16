package com.dealabs.landchat.models;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "chat_rooms")
public class ChatRoom {

    @PrimaryKey
    @NonNull
    public String roomId;

    public String roomName;
    public String hostIp;
    public int port;
    public String roomCode;
    public String password;
    public boolean isPrivate;
    public String peerUserId;
    public String lastMessage;
    public long lastMessageTime;
    public int unreadCount;
    public boolean isHostedByMe;

    public ChatRoom() {
        this.roomId = "";
        this.port = 5000;
    }
}
