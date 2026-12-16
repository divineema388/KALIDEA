package com.dealabs.landchat.activities;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.dealabs.landchat.R;
import com.dealabs.landchat.utils.PrefsManager;

public class SetupActivity extends AppCompatActivity {

    private final String[] EMOJIS = {"😎", "🦊", "🚀", "🎧", "⚡", "🐼", "🛡️", "🔥"};
    private final String[] COLORS = {"#128C7E", "#075E54", "#2563EB", "#7C3AED", "#D97706", "#DC2626"};

    private int emojiIdx = 0;
    private int colorIdx = 0;
    private TextView tvAvatarPreview;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_setup);

        PrefsManager prefs = new PrefsManager(this);
        tvAvatarPreview = findViewById(R.id.tvAvatarPreview);
        EditText etName = findViewById(R.id.etDisplayName);
        EditText etAbout = findViewById(R.id.etAbout);
        Button btnNextEmoji = findViewById(R.id.btnCycleEmoji);
        Button btnNextColor = findViewById(R.id.btnCycleColor);
        Button btnSave = findViewById(R.id.btnSaveProfile);

        updatePreview();

        btnNextEmoji.setOnClickListener(v -> {
            emojiIdx = (emojiIdx + 1) % EMOJIS.length;
            updatePreview();
        });

        btnNextColor.setOnClickListener(v -> {
            colorIdx = (colorIdx + 1) % COLORS.length;
            updatePreview();
        });

        btnSave.setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            if (name.isEmpty()) {
                Toast.makeText(this, "Please enter a Display Name", Toast.LENGTH_SHORT).show();
                return;
            }
            String about = etAbout.getText().toString().trim();
            if (about.isEmpty()) about = "Hey there! I'm using DEA Labs LAN Chat";
            prefs.saveProfile(name, COLORS[colorIdx], EMOJIS[emojiIdx], about);
            startActivity(new Intent(this, HomeActivity.class));
            finish();
        });
    }

    private void updatePreview() {
        tvAvatarPreview.setText(EMOJIS[emojiIdx]);
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.OVAL);
        bg.setColor(Color.parseColor(COLORS[colorIdx]));
        tvAvatarPreview.setBackground(bg);
    }
}
