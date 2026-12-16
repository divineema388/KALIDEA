package com.dealabs.landchat.activities;

import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.dealabs.landchat.R;
import com.dealabs.landchat.adapters.UsersAdapter;
import com.dealabs.landchat.database.ChatDatabase;
import com.dealabs.landchat.models.ChatRoom;
import com.dealabs.landchat.models.User;
import com.dealabs.landchat.network.ChatServer;
import com.dealabs.landchat.network.LanSessionManager;
import com.dealabs.landchat.utils.NetworkUtils;
import com.dealabs.landchat.utils.PrefsManager;
import com.dealabs.landchat.utils.QrUtils;

import java.util.List;
import java.util.UUID;

public class HostActivity extends AppCompatActivity {

    private String hostIp;
    private final int port = ChatServer.DEFAULT_PORT;
    private String roomCode;
    private String roomId;
    private ChatServer server;
    private UsersAdapter usersAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_host);

        hostIp = NetworkUtils.getLocalIpAddress();
        roomCode = NetworkUtils.generateRoomCode("DEA");
        roomId = "room_" + UUID.randomUUID().toString().substring(0, 8);

        EditText etRoomName = findViewById(R.id.etHostRoomName);
        EditText etPassword = findViewById(R.id.etHostPassword);
        TextView tvIpPort = findViewById(R.id.tvHostIpPort);
        TextView tvRoomCode = findViewById(R.id.tvHostRoomCode);
        ImageView ivQr = findViewById(R.id.ivHostQr);
        Button btnStartHosting = findViewById(R.id.btnStartHosting);
        Button btnShare = findViewById(R.id.btnShareRoom);
        Button btnHotspotHelp = findViewById(R.id.btnHotspotHelper);
        RecyclerView rvUsers = findViewById(R.id.rvConnectedUsers);

        tvIpPort.setText("Host IP: " + hostIp + "  ·  Port: " + port);
        tvRoomCode.setText("Room Code: " + roomCode);

        rvUsers.setLayoutManager(new LinearLayoutManager(this));
        usersAdapter = new UsersAdapter(this);
        rvUsers.setAdapter(usersAdapter);

        Runnable refreshQr = () -> {
            String rName = etRoomName.getText().toString().trim();
            if (rName.isEmpty()) rName = "DEA LAN Room";
            String pass = etPassword.getText().toString().trim();
            String payload = QrUtils.encodeRoomPayload(hostIp, port, rName, roomCode, pass);
            Bitmap bmp = QrUtils.generateQrBitmap(payload, 440);
            if (bmp != null) ivQr.setImageBitmap(bmp);
        };
        refreshQr.run();

        btnHotspotHelp.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("Hotspot & Wi-Fi Setup Helper")
                .setMessage("1. Turn on Mobile Hotspot on Host phone (or connect all phones to the same Wi-Fi router).\n\n2. Connect Joiner phones to that Hotspot / Wi-Fi.\n\n3. Tap Start Hosting on Host, then Scan QR or Auto-Scan on Joiner phones.")
                .setPositiveButton("Got it", null)
                .show());

        btnShare.setOnClickListener(v -> {
            String rName = etRoomName.getText().toString().trim();
            if (rName.isEmpty()) rName = "DEA LAN Room";
            String shareText = "Join DEA Labs LAN Chat!\nRoom: " + rName
                    + "\nIP: " + hostIp + "\nPort: " + port + "\nCode: " + roomCode;
            Intent sendIntent = new Intent(Intent.ACTION_SEND);
            sendIntent.setType("text/plain");
            sendIntent.putExtra(Intent.EXTRA_TEXT, shareText);
            startActivity(Intent.createChooser(sendIntent, "Share Room Details"));
        });

        btnStartHosting.setOnClickListener(v -> {
            String rName = etRoomName.getText().toString().trim();
            if (rName.isEmpty()) rName = "DEA LAN Room";
            String pass = etPassword.getText().toString().trim();
            refreshQr.run();

            PrefsManager prefs = new PrefsManager(this);
            User hostUser = prefs.getLocalUser();
            hostUser.ipAddress = hostIp;

            server = new ChatServer(port, roomId, rName, roomCode, pass, hostUser);
            LanSessionManager.getInstance().attachHostServer(this, server, roomId, rName);
            LanSessionManager.getInstance().setListener(new LanSessionManager.SessionListener() {
                @Override
                public void onConnectionStateChanged(String stateLabel, boolean connected) {}

                @Override
                public void onUserListUpdated(List<User> users) {
                    runOnUiThread(() -> usersAdapter.setUsers(users));
                }

                @Override
                public void onTypingChanged(String userId, String userName, boolean typing, boolean isPrivate) {}
            });
            server.start();

            String finalName = rName;
            ChatDatabase.dbExecutor.execute(() -> {
                ChatRoom room = new ChatRoom();
                room.roomId = roomId;
                room.roomName = finalName;
                room.hostIp = hostIp;
                room.port = port;
                room.roomCode = roomCode;
                room.password = pass;
                room.isHostedByMe = true;
                room.lastMessage = "Hosting started on " + hostIp + ":" + port;
                room.lastMessageTime = System.currentTimeMillis();
                ChatDatabase.getInstance(this).chatRoomDao().upsert(room);
            });

            Toast.makeText(this, "Hosting started on port " + port, Toast.LENGTH_SHORT).show();
            Intent chatIntent = new Intent(this, ChatActivity.class);
            chatIntent.putExtra("roomId", roomId);
            chatIntent.putExtra("roomName", finalName);
            chatIntent.putExtra("isHost", true);
            startActivity(chatIntent);
        });
    }
}
