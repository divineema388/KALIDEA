package com.dealabs.landchat.models;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "users")
public class User {

    @PrimaryKey
    @NonNull
    public String userId;

    public String displayName;
    public String avatarColor;
    public String avatarEmoji;
    public String about;
    public String ipAddress;
    public boolean online;
    public boolean typing;
    public boolean blocked;
    public long lastSeen;
    public int unreadPrivateCount;

    public User() {
        this.userId = "";
        this.about = "Hey there! I'm using DEA Labs LAN Chat";
        this.avatarColor = "#128C7E";
        this.avatarEmoji = "😎";
    }

    public User(@NonNull String userId, String displayName, String avatarColor, String avatarEmoji, String about) {
        this.userId = userId;
        this.displayName = displayName;
        this.avatarColor = avatarColor;
        this.avatarEmoji = avatarEmoji;
        this.about = about;
        this.online = true;
        this.lastSeen = System.currentTimeMillis();
    }
}
