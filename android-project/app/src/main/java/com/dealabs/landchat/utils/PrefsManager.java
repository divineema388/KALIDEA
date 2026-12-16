package com.dealabs.landchat.utils;

import android.content.Context;
import android.content.SharedPreferences;

import com.dealabs.landchat.models.User;

import java.util.UUID;

public class PrefsManager {

    private static final String PREFS_NAME = "dea_labs_lan_chat_prefs";
    private final SharedPreferences prefs;

    public PrefsManager(Context context) {
        this.prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public boolean isProfileConfigured() {
        return prefs.getBoolean("profile_configured", false);
    }

    public String getUserId() {
        String id = prefs.getString("user_id", null);
        if (id == null) {
            id = "usr_" + UUID.randomUUID().toString().substring(0, 8);
            prefs.edit().putString("user_id", id).apply();
        }
        return id;
    }

    public void saveProfile(String displayName, String avatarColor, String avatarEmoji, String about) {
        prefs.edit()
                .putString("display_name", displayName)
                .putString("avatar_color", avatarColor)
                .putString("avatar_emoji", avatarEmoji)
                .putString("about", about)
                .putBoolean("profile_configured", true)
                .apply();
    }

    public User getLocalUser() {
        return new User(
                getUserId(),
                prefs.getString("display_name", "Android Peer"),
                prefs.getString("avatar_color", "#128C7E"),
                prefs.getString("avatar_emoji", "😎"),
                prefs.getString("about", "Hey there! I'm using DEA Labs LAN Chat")
        );
    }

    // Appearance Settings
    public boolean isDarkMode() { return prefs.getBoolean("dark_mode", false); }
    public void setDarkMode(boolean v) { prefs.edit().putBoolean("dark_mode", v).apply(); }

    public int getWallpaperIndex() { return prefs.getInt("wallpaper_index", 0); }
    public void setWallpaperIndex(int idx) { prefs.edit().putInt("wallpaper_index", idx).apply(); }

    public String getBubbleColor() { return prefs.getString("bubble_color", "#DCF8C6"); }
    public void setBubbleColor(String hex) { prefs.edit().putString("bubble_color", hex).apply(); }

    public String getFontSize() { return prefs.getString("font_size", "medium"); }
    public void setFontSize(String size) { prefs.edit().putString("font_size", size).apply(); }

    // Notification Settings
    public boolean isNotificationsEnabled() { return prefs.getBoolean("notif_enabled", true); }
    public void setNotificationsEnabled(boolean v) { prefs.edit().putBoolean("notif_enabled", v).apply(); }

    public boolean isNotificationSoundEnabled() { return prefs.getBoolean("notif_sound", true); }
    public void setNotificationSoundEnabled(boolean v) { prefs.edit().putBoolean("notif_sound", v).apply(); }

    public boolean isNotificationVibrateEnabled() { return prefs.getBoolean("notif_vibrate", true); }
    public void setNotificationVibrateEnabled(boolean v) { prefs.edit().putBoolean("notif_vibrate", v).apply(); }

    public boolean isShowMessagePreview() { return prefs.getBoolean("notif_preview", true); }
    public void setShowMessagePreview(boolean v) { prefs.edit().putBoolean("notif_preview", v).apply(); }

    public boolean isPrivateNotificationsEnabled() { return prefs.getBoolean("notif_private", true); }
    public void setPrivateNotificationsEnabled(boolean v) { prefs.edit().putBoolean("notif_private", v).apply(); }

    public boolean isGroupNotificationsEnabled() { return prefs.getBoolean("notif_group", true); }
    public void setGroupNotificationsEnabled(boolean v) { prefs.edit().putBoolean("notif_group", v).apply(); }

    // Chat Settings
    public boolean isEnterToSend() { return prefs.getBoolean("enter_to_send", false); }
    public void setEnterToSend(boolean v) { prefs.edit().putBoolean("enter_to_send", v).apply(); }

    public boolean isShowTime() { return prefs.getBoolean("show_time", true); }
    public void setShowTime(boolean v) { prefs.edit().putBoolean("show_time", v).apply(); }

    public boolean isReadReceiptsEnabled() { return prefs.getBoolean("read_receipts", true); }
    public void setReadReceiptsEnabled(boolean v) { prefs.edit().putBoolean("read_receipts", v).apply(); }

    public boolean isAutoDownloadImages() { return prefs.getBoolean("auto_download_images", true); }
    public void setAutoDownloadImages(boolean v) { prefs.edit().putBoolean("auto_download_images", v).apply(); }

    // Privacy Settings
    public boolean isShowOnlineStatus() { return prefs.getBoolean("show_online", true); }
    public void setShowOnlineStatus(boolean v) { prefs.edit().putBoolean("show_online", v).apply(); }

    public boolean isShowTypingIndicator() { return prefs.getBoolean("show_typing", true); }
    public void setShowTypingIndicator(boolean v) { prefs.edit().putBoolean("show_typing", v).apply(); }
}
