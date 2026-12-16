package com.dealabs.landchat.database;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.dealabs.landchat.models.User;

import java.util.List;

@Dao
public interface UserDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsert(User user);

    @Query("SELECT * FROM users ORDER BY online DESC, displayName ASC")
    LiveData<List<User>> getAllUsers();

    @Query("SELECT * FROM users WHERE online = 1 ORDER BY displayName ASC")
    LiveData<List<User>> getOnlineUsers();

    @Query("SELECT * FROM users WHERE blocked = 1 ORDER BY displayName ASC")
    LiveData<List<User>> getBlockedUsers();

    @Query("SELECT * FROM users WHERE userId = :userId LIMIT 1")
    User getUserById(String userId);

    @Query("UPDATE users SET blocked = :blocked WHERE userId = :userId")
    void setBlocked(String userId, boolean blocked);

    @Query("UPDATE users SET online = :online, lastSeen = :lastSeen WHERE userId = :userId")
    void setOnlineStatus(String userId, boolean online, long lastSeen);

    @Query("UPDATE users SET typing = :typing WHERE userId = :userId")
    void setTyping(String userId, boolean typing);

    @Query("UPDATE users SET unreadPrivateCount = unreadPrivateCount + 1 WHERE userId = :userId")
    void incrementUnread(String userId);

    @Query("UPDATE users SET unreadPrivateCount = 0 WHERE userId = :userId")
    void clearUnread(String userId);

    @Query("DELETE FROM users")
    void clearAll();
}
