package com.dealabs.landchat.network;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.os.Binder;
import android.os.Build;
import android.os.IBinder;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import com.dealabs.landchat.R;
import com.dealabs.landchat.activities.ChatActivity;
import com.dealabs.landchat.models.User;
import com.dealabs.landchat.utils.PrefsManager;

public class ChatHostService extends Service {

    private static final String CHANNEL_ID = "dea_lan_host_service";
    private static final int FOREGROUND_ID = 4001;

    private final IBinder binder = new HostBinder();
    private ChatServer chatServer;

    public class HostBinder extends Binder {
        public ChatHostService getService() {
            return ChatHostService.this;
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannel();
    }

    public void startHosting(int port, String roomId, String roomName, String roomCode, String password, ChatServer.ServerListener listener) {
        PrefsManager prefs = new PrefsManager(this);
        User host = prefs.getLocalUser();
        chatServer = new ChatServer(port, roomId, roomName, roomCode, password, host);
        chatServer.setListener(listener);
        chatServer.start();

        Intent openIntent = new Intent(this, ChatActivity.class);
        openIntent.putExtra("roomId", roomId);
        openIntent.putExtra("roomName", roomName);
        openIntent.putExtra("isHost", true);
        PendingIntent pi = PendingIntent.getActivity(this, 0, openIntent, PendingIntent.FLAG_IMMUTABLE);

        Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("Hosting: " + roomName)
                .setContentText("DEA Labs LAN Chat listening on port " + port)
                .setSmallIcon(R.drawable.ic_shield_lan)
                .setContentIntent(pi)
                .setOngoing(true)
                .build();

        startForeground(FOREGROUND_ID, notification);
    }

    public ChatServer getServer() {
        return chatServer;
    }

    public void stopHosting() {
        if (chatServer != null) {
            chatServer.stop();
            chatServer = null;
        }
        stopForeground(STOP_FOREGROUND_REMOVE);
        stopSelf();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return binder;
    }

    @Override
    public void onDestroy() {
        if (chatServer != null) chatServer.stop();
        super.onDestroy();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "LAN Host Service",
                    NotificationManager.IMPORTANCE_LOW
            );
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (nm != null) nm.createNotificationChannel(channel);
        }
    }
}
