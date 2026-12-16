package com.dealabs.landchat.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.dealabs.landchat.R;
import com.dealabs.landchat.adapters.RecentRoomsAdapter;
import com.dealabs.landchat.database.ChatDatabase;
import com.dealabs.landchat.models.User;
import com.dealabs.landchat.utils.PrefsManager;

public class HomeActivity extends AppCompatActivity {

    private RecentRoomsAdapter roomsAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        PrefsManager prefs = new PrefsManager(this);
        User me = prefs.getLocalUser();

        TextView tvWelcome = findViewById(R.id.tvHomeUser);
        tvWelcome.setText(me.avatarEmoji + " " + me.displayName);

        LinearLayout btnHost = findViewById(R.id.cardHostChat);
        LinearLayout btnJoin = findViewById(R.id.cardJoinChat);
        ImageButton btnSettings = findViewById(R.id.btnHomeSettings);
        ImageButton btnProfile = findViewById(R.id.btnHomeProfile);
        RecyclerView rvRecent = findViewById(R.id.rvRecentRooms);
        TextView tvEmpty = findViewById(R.id.tvEmptyRecent);

        btnHost.setOnClickListener(v -> startActivity(new Intent(this, HostActivity.class)));
        btnJoin.setOnClickListener(v -> startActivity(new Intent(this, JoinActivity.class)));
        btnSettings.setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));
        btnProfile.setOnClickListener(v -> startActivity(new Intent(this, ProfileActivity.class)));

        rvRecent.setLayoutManager(new LinearLayoutManager(this));
        roomsAdapter = new RecentRoomsAdapter(this, room -> {
            ChatDatabase.dbExecutor.execute(() -> ChatDatabase.getInstance(this).chatRoomDao().clearUnread(room.roomId));
            if (room.isPrivate) {
                Intent i = new Intent(this, PrivateChatActivity.class);
                i.putExtra("peerId", room.peerUserId);
                i.putExtra("peerName", room.roomName);
                startActivity(i);
            } else {
                Intent i = new Intent(this, ChatActivity.class);
                i.putExtra("roomId", room.roomId);
                i.putExtra("roomName", room.roomName);
                i.putExtra("isHost", room.isHostedByMe);
                startActivity(i);
            }
        });
        rvRecent.setAdapter(roomsAdapter);

        ChatDatabase.getInstance(this).chatRoomDao().getAllRooms().observe(this, rooms -> {
            roomsAdapter.setRooms(rooms);
            tvEmpty.setVisibility(rooms == null || rooms.isEmpty() ? View.VISIBLE : View.GONE);
        });
    }
}
