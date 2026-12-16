package com.dealabs.landchat.models;

public class Reaction {
    public String emoji;
    public String userId;
    public String userName;
    public long timestamp;

    public Reaction() {}

    public Reaction(String emoji, String userId, String userName) {
        this.emoji = emoji;
        this.userId = userId;
        this.userName = userName;
        this.timestamp = System.currentTimeMillis();
    }
}
