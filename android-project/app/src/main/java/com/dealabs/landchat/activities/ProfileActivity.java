package com.dealabs.landchat.activities;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.dealabs.landchat.R;
import com.dealabs.landchat.models.User;
import com.dealabs.landchat.utils.PrefsManager;

public class ProfileActivity extends AppCompatActivity {

    private final String[] EMOJIS = {"😎", "🦊", "🚀", "🎧", "⚡", "🐼", "🛡️", "🔥"};
    private final String[] COLORS = {"#128C7E", "#075E54", "#2563EB", "#7C3AED", "#D97706", "#DC2626"};

    private int emojiIdx = 0;
    private int colorIdx = 0;
    private TextView tvAvatar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        PrefsManager prefs = new PrefsManager(this);
        User current = prefs.getLocalUser();

        tvAvatar = findViewById(R.id.tvProfileAvatar);
        EditText etName = findViewById(R.id.etProfileName);
        EditText etAbout = findViewById(R.id.etProfileAbout);
        Button btnEmoji = findViewById(R.id.btnProfileEmoji);
        Button btnColor = findViewById(R.id.btnProfileColor);
        Button btnSave = findViewById(R.id.btnProfileSave);

        etName.setText(current.displayName);
        etAbout.setText(current.about);
        for (int i = 0; i < EMOJIS.length; i++) if (EMOJIS[i].equals(current.avatarEmoji)) emojiIdx = i;
        for (int i = 0; i < COLORS.length; i++) if (COLORS[i].equals(current.avatarColor)) colorIdx = i;

        refreshAvatar();

        btnEmoji.setOnClickListener(v -> { emojiIdx = (emojiIdx + 1) % EMOJIS.length; refreshAvatar(); });
        btnColor.setOnClickListener(v -> { colorIdx = (colorIdx + 1) % COLORS.length; refreshAvatar(); });
        btnSave.setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            if (name.isEmpty()) return;
            String about = etAbout.getText().toString().trim();
            prefs.saveProfile(name, COLORS[colorIdx], EMOJIS[emojiIdx], about);
            Toast.makeText(this, "Profile updated", Toast.LENGTH_SHORT).show();
            finish();
        });
    }

    private void refreshAvatar() {
        tvAvatar.setText(EMOJIS[emojiIdx]);
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.OVAL);
        bg.setColor(Color.parseColor(COLORS[colorIdx]));
        tvAvatar.setBackground(bg);
    }
}
