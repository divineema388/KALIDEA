package com.dealabs.landchat.database;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.dealabs.landchat.models.Message;

import java.util.List;

@Dao
public interface MessageDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(Message message);

    @Update
    void update(Message message);

    @Query("SELECT * FROM messages WHERE roomId = :roomId AND deletedForMe = 0 ORDER BY timestamp ASC")
    LiveData<List<Message>> getMessagesForRoom(String roomId);

    @Query("SELECT * FROM messages WHERE roomId = :roomId AND deletedForMe = 0 ORDER BY timestamp ASC")
    List<Message> getMessagesForRoomSync(String roomId);

    @Query("SELECT * FROM messages WHERE ((senderId = :peerId AND targetUserId = :myId) OR (senderId = :myId AND targetUserId = :peerId)) AND type = 'private_message' AND deletedForMe = 0 ORDER BY timestamp ASC")
    LiveData<List<Message>> getPrivateMessages(String myId, String peerId);

    @Query("SELECT * FROM messages WHERE messageId = :messageId LIMIT 1")
    Message getById(String messageId);

    @Query("SELECT * FROM messages WHERE roomId = :roomId AND pinned = 1 AND deletedForMe = 0 ORDER BY timestamp DESC LIMIT 1")
    LiveData<Message> getPinnedMessage(String roomId);

    @Query("SELECT * FROM messages WHERE roomId = :roomId AND deletedForMe = 0 AND content LIKE '%' || :query || '%' ORDER BY timestamp ASC")
    List<Message> searchInRoom(String roomId, String query);

    @Query("UPDATE messages SET status = :status WHERE messageId = :messageId")
    void updateStatus(String messageId, int status);

    @Query("UPDATE messages SET content = :newContent, edited = 1 WHERE messageId = :messageId")
    void editMessage(String messageId, String newContent);

    @Query("UPDATE messages SET deletedForEveryone = 1, content = 'This message was deleted' WHERE messageId = :messageId")
    void deleteForEveryone(String messageId);

    @Query("UPDATE messages SET deletedForMe = 1 WHERE messageId = :messageId")
    void deleteForMe(String messageId);

    @Query("UPDATE messages SET pinned = :pinned WHERE messageId = :messageId")
    void setPinned(String messageId, boolean pinned);

    @Query("UPDATE messages SET reactionsJson = :reactionsJson WHERE messageId = :messageId")
    void updateReactions(String messageId, String reactionsJson);

    @Query("DELETE FROM messages")
    void clearAll();
}
