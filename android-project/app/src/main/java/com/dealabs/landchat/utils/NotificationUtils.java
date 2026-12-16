package com.dealabs.landchat.utils;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.media.RingtoneManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;

import com.dealabs.landchat.R;
import com.dealabs.landchat.activities.ChatActivity;
import com.dealabs.landchat.activities.PrivateChatActivity;

public class NotificationUtils {

    private static final String GROUP_CHANNEL_ID = "dea_group_messages";
    private static final String PRIVATE_CHANNEL_ID = "dea_private_messages";

    public static void ensureChannels(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager nm = context.getSystemService(NotificationManager.class);
            if (nm == null) return;

            NotificationChannel groupChannel = new NotificationChannel(
                    GROUP_CHANNEL_ID, "Group Chat Messages", NotificationManager.IMPORTANCE_HIGH);
            groupChannel.enableVibration(true);
            groupChannel.setShowBadge(true);

            NotificationChannel privateChannel = new NotificationChannel(
                    PRIVATE_CHANNEL_ID, "Private Chat Messages", NotificationManager.IMPORTANCE_HIGH);
            privateChannel.enableVibration(true);
            privateChannel.setShowBadge(true);

            nm.createNotificationChannel(groupChannel);
            nm.createNotificationChannel(privateChannel);
        }
    }

    public static void showMessageNotification(
            Context context,
            boolean isPrivate,
            String roomId,
            String roomName,
            String senderId,
            String senderName,
            String senderEmoji,
            String messageText,
            int unreadCount
    ) {
        PrefsManager prefs = new PrefsManager(context);
        if (!prefs.isNotificationsEnabled()) return;
        if (isPrivate && !prefs.isPrivateNotificationsEnabled()) return;
        if (!isPrivate && !prefs.isGroupNotificationsEnabled()) return;

        ensureChannels(context);
        String channelId = isPrivate ? PRIVATE_CHANNEL_ID : GROUP_CHANNEL_ID;

        Intent intent;
        if (isPrivate) {
            intent = new Intent(context, PrivateChatActivity.class);
            intent.putExtra("peerId", senderId);
            intent.putExtra("peerName", senderName);
        } else {
            intent = new Intent(context, ChatActivity.class);
            intent.putExtra("roomId", roomId);
            intent.putExtra("roomName", roomName);
        }
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);

        PendingIntent pi = PendingIntent.getActivity(
                context,
                (isPrivate ? senderId : roomId).hashCode(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        String preview = prefs.isShowMessagePreview() ? messageText : "New encrypted LAN message";

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_shield_lan)
                .setContentTitle(senderEmoji + " " + senderName + (isPrivate ? "" : " · " + roomName))
                .setContentText(preview)
                .setNumber(unreadCount)
                .setAutoCancel(true)
                .setContentIntent(pi)
                .setPriority(NotificationCompat.PRIORITY_HIGH);

        if (prefs.isNotificationSoundEnabled()) {
            builder.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION));
        } else {
            builder.setSilent(true);
        }

        if (prefs.isNotificationVibrateEnabled()) {
            builder.setVibrate(new long[]{0, 180, 90, 180});
        }

        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) {
            nm.notify((isPrivate ? senderId : roomId).hashCode(), builder.build());
        }
    }
}
