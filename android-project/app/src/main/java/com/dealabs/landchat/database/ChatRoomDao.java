package com.dealabs.landchat.database;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.dealabs.landchat.models.ChatRoom;

import java.util.List;

@Dao
public interface ChatRoomDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsert(ChatRoom room);

    @Query("SELECT * FROM chat_rooms ORDER BY lastMessageTime DESC")
    LiveData<List<ChatRoom>> getAllRooms();

    @Query("SELECT * FROM chat_rooms WHERE roomId = :roomId LIMIT 1")
    ChatRoom getById(String roomId);

    @Query("UPDATE chat_rooms SET lastMessage = :lastMsg, lastMessageTime = :time, unreadCount = unreadCount + 1 WHERE roomId = :roomId")
    void updateLastMessageWithUnread(String roomId, String lastMsg, long time);

    @Query("UPDATE chat_rooms SET lastMessage = :lastMsg, lastMessageTime = :time WHERE roomId = :roomId")
    void updateLastMessage(String roomId, String lastMsg, long time);

    @Query("UPDATE chat_rooms SET unreadCount = 0 WHERE roomId = :roomId")
    void clearUnread(String roomId);

    @Query("DELETE FROM chat_rooms")
    void clearAll();
}
