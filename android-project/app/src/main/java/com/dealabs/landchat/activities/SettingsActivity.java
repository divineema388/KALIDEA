package com.dealabs.landchat.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;

import com.dealabs.landchat.R;
import com.dealabs.landchat.database.ChatDatabase;
import com.dealabs.landchat.utils.PrefsManager;
import com.google.android.material.switchmaterial.SwitchMaterial;

public class SettingsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        PrefsManager prefs = new PrefsManager(this);

        // Profile
        Button btnEditProfile = findViewById(R.id.btnOpenProfileSettings);
        btnEditProfile.setOnClickListener(v -> startActivity(new Intent(this, ProfileActivity.class)));

        // Appearance
        SwitchMaterial swDarkMode = findViewById(R.id.swDarkMode);
        swDarkMode.setChecked(prefs.isDarkMode());
        swDarkMode.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.setDarkMode(isChecked);
            AppCompatDelegate.setDefaultNightMode(
                    isChecked ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO
            );
        });

        Button btnWallpaper = findViewById(R.id.btnPickWallpaper);
        btnWallpaper.setOnClickListener(v -> {
            String[] names = {"Classic Doodle", "Sage Mint", "Lavender Dusk", "Sky Slate", "Minimal Chalk"};
            new AlertDialog.Builder(this)
                    .setTitle("Choose Chat Wallpaper")
                    .setSingleChoiceItems(names, prefs.getWallpaperIndex(), (d, which) -> {
                        prefs.setWallpaperIndex(which);
                        d.dismiss();
                        Toast.makeText(this, "Wallpaper: " + names[which], Toast.LENGTH_SHORT).show();
                    }).show();
        });

        RadioGroup rgFont = findViewById(R.id.rgFontSize);
        if ("small".equals(prefs.getFontSize())) rgFont.check(R.id.rbFontSmall);
        else if ("large".equals(prefs.getFontSize())) rgFont.check(R.id.rbFontLarge);
        else rgFont.check(R.id.rbFontMedium);

        rgFont.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.rbFontSmall) prefs.setFontSize("small");
            else if (checkedId == R.id.rbFontLarge) prefs.setFontSize("large");
            else prefs.setFontSize("medium");
        });

        // Notifications
        SwitchMaterial swNotif = findViewById(R.id.swNotifications);
        SwitchMaterial swSound = findViewById(R.id.swNotifSound);
        SwitchMaterial swVibrate = findViewById(R.id.swNotifVibrate);
        SwitchMaterial swPreview = findViewById(R.id.swNotifPreview);
        SwitchMaterial swPrivateNotif = findViewById(R.id.swPrivateNotif);
        SwitchMaterial swGroupNotif = findViewById(R.id.swGroupNotif);

        swNotif.setChecked(prefs.isNotificationsEnabled());
        swSound.setChecked(prefs.isNotificationSoundEnabled());
        swVibrate.setChecked(prefs.isNotificationVibrateEnabled());
        swPreview.setChecked(prefs.isShowMessagePreview());
        swPrivateNotif.setChecked(prefs.isPrivateNotificationsEnabled());
        swGroupNotif.setChecked(prefs.isGroupNotificationsEnabled());

        swNotif.setOnCheckedChangeListener((b, c) -> prefs.setNotificationsEnabled(c));
        swSound.setOnCheckedChangeListener((b, c) -> prefs.setNotificationSoundEnabled(c));
        swVibrate.setOnCheckedChangeListener((b, c) -> prefs.setNotificationVibrateEnabled(c));
        swPreview.setOnCheckedChangeListener((b, c) -> prefs.setShowMessagePreview(c));
        swPrivateNotif.setOnCheckedChangeListener((b, c) -> prefs.setPrivateNotificationsEnabled(c));
        swGroupNotif.setOnCheckedChangeListener((b, c) -> prefs.setGroupNotificationsEnabled(c));

        // Chat Settings
        SwitchMaterial swEnterSend = findViewById(R.id.swEnterToSend);
        SwitchMaterial swShowTime = findViewById(R.id.swShowTime);
        SwitchMaterial swReadReceipts = findViewById(R.id.swReadReceipts);
        SwitchMaterial swAutoDownload = findViewById(R.id.swAutoDownload);

        swEnterSend.setChecked(prefs.isEnterToSend());
        swShowTime.setChecked(prefs.isShowTime());
        swReadReceipts.setChecked(prefs.isReadReceiptsEnabled());
        swAutoDownload.setChecked(prefs.isAutoDownloadImages());

        swEnterSend.setOnCheckedChangeListener((b, c) -> prefs.setEnterToSend(c));
        swShowTime.setOnCheckedChangeListener((b, c) -> prefs.setShowTime(c));
        swReadReceipts.setOnCheckedChangeListener((b, c) -> prefs.setReadReceiptsEnabled(c));
        swAutoDownload.setOnCheckedChangeListener((b, c) -> prefs.setAutoDownloadImages(c));

        Button btnClearHistory = findViewById(R.id.btnClearChatHistory);
        btnClearHistory.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("Clear All Chat History?")
                .setMessage("All locally saved group and private messages will be erased.")
                .setPositiveButton("Clear", (d, w) -> ChatDatabase.dbExecutor.execute(() -> {
                    ChatDatabase.getInstance(this).messageDao().clearAll();
                    ChatDatabase.getInstance(this).chatRoomDao().clearAll();
                    runOnUiThread(() -> Toast.makeText(this, "Chat history cleared", Toast.LENGTH_SHORT).show());
                }))
                .setNegativeButton("Cancel", null)
                .show());

        // Privacy Settings
        SwitchMaterial swOnlineStatus = findViewById(R.id.swShowOnline);
        SwitchMaterial swTyping = findViewById(R.id.swShowTyping);
        swOnlineStatus.setChecked(prefs.isShowOnlineStatus());
        swTyping.setChecked(prefs.isShowTypingIndicator());
        swOnlineStatus.setOnCheckedChangeListener((b, c) -> prefs.setShowOnlineStatus(c));
        swTyping.setOnCheckedChangeListener((b, c) -> prefs.setShowTypingIndicator(c));

        TextView tvAbout = findViewById(R.id.tvAboutInfo);
        tvAbout.setText("DEA Labs LAN Chat v1.0.0\nDeveloper: DEA Labs\nOffline P2P Socket Messenger");
    }
}
