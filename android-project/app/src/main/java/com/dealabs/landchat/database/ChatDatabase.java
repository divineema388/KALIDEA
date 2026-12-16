package com.dealabs.landchat.database;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import com.dealabs.landchat.models.ChatRoom;
import com.dealabs.landchat.models.Message;
import com.dealabs.landchat.models.User;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Database(entities = {Message.class, User.class, ChatRoom.class}, version = 1, exportSchema = false)
public abstract class ChatDatabase extends RoomDatabase {

    public abstract MessageDao messageDao();
    public abstract UserDao userDao();
    public abstract ChatRoomDao chatRoomDao();

    private static volatile ChatDatabase INSTANCE;
    public static final ExecutorService dbExecutor = Executors.newFixedThreadPool(4);

    public static ChatDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (ChatDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                            context.getApplicationContext(),
                            ChatDatabase.class,
                            "dea_labs_lan_chat.db"
                    ).fallbackToDestructiveMigration().build();
                }
            }
        }
        return INSTANCE;
    }
}
