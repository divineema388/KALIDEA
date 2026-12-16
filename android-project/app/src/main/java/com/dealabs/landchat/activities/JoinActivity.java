package com.dealabs.landchat.activities;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.appcompat.app.AppCompatActivity;

import com.dealabs.landchat.R;
import com.dealabs.landchat.database.ChatDatabase;
import com.dealabs.landchat.models.ChatRoom;
import com.dealabs.landchat.network.ChatServer;
import com.dealabs.landchat.network.LanScanner;
import com.dealabs.landchat.network.LanSessionManager;
import com.journeyapps.barcodescanner.ScanContract;
import com.journeyapps.barcodescanner.ScanOptions;

import java.util.List;

public class JoinActivity extends AppCompatActivity {

    private EditText etIp, etPort, etRoomName, etPassword;
    private TextView tvScanResult;

    private final ActivityResultLauncher<ScanOptions> qrLauncher = registerForActivityResult(
            new ScanContract(),
            result -> {
                if (result.getContents() != null) {
                    parseQrAndJoin(result.getContents());
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_join);

        etIp = findViewById(R.id.etJoinIp);
        etPort = findViewById(R.id.etJoinPort);
        etRoomName = findViewById(R.id.etJoinRoomName);
        etPassword = findViewById(R.id.etJoinPassword);
        tvScanResult = findViewById(R.id.tvScanResult);

        etPort.setText(String.valueOf(ChatServer.DEFAULT_PORT));

        Button btnScanLan = findViewById(R.id.btnAutoScanLan);
        Button btnScanQr = findViewById(R.id.btnScanQr);
        Button btnJoin = findViewById(R.id.btnJoinChat);

        btnScanLan.setOnClickListener(v -> {
            tvScanResult.setText("Scanning local Wi-Fi / Hotspot for hosts...");
            LanScanner.scanForHosts(new LanScanner.ScanCallback() {
                @Override
                public void onHostsFound(List<LanScanner.DiscoveredHost> hosts) {
                    runOnUiThread(() -> {
                        if (hosts.isEmpty()) {
                            tvScanResult.setText("No hosts detected automatically. Enter Host IP manually.");
                        } else {
                            LanScanner.DiscoveredHost first = hosts.get(0);
                            etIp.setText(first.hostIp);
                            etPort.setText(String.valueOf(first.port));
                            etRoomName.setText(first.roomName);
                            tvScanResult.setText("Found: " + first.roomName + " (" + first.hostIp + ")");
                        }
                    });
                }

                @Override
                public void onScanError(String error) {
                    runOnUiThread(() -> tvScanResult.setText("Scan failed: " + error));
                }
            });
        });

        btnScanQr.setOnClickListener(v -> {
            ScanOptions options = new ScanOptions();
            options.setPrompt("Scan Host QR Code");
            options.setBeepEnabled(true);
            options.setOrientationLocked(false);
            qrLauncher.launch(options);
        });

        btnJoin.setOnClickListener(v -> joinRoom());
    }

    private void parseQrAndJoin(String payload) {
        try {
            Uri uri = Uri.parse(payload);
            String ip = uri.getQueryParameter("ip");
            String portStr = uri.getQueryParameter("port");
            String room = uri.getQueryParameter("room");
            String pass = uri.getQueryParameter("pass");
            if (ip != null) etIp.setText(ip);
            if (portStr != null) etPort.setText(portStr);
            if (room != null) etRoomName.setText(room);
            if (pass != null) etPassword.setText(pass);
            joinRoom();
        } catch (Exception e) {
            Toast.makeText(this, "Invalid QR code", Toast.LENGTH_SHORT).show();
        }
    }

    private void joinRoom() {
        String ip = etIp.getText().toString().trim();
        String portStr = etPort.getText().toString().trim();
        String roomName = etRoomName.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        if (ip.isEmpty()) {
            Toast.makeText(this, "Enter Host IP address", Toast.LENGTH_SHORT).show();
            return;
        }
        int port = portStr.isEmpty() ? 5000 : Integer.parseInt(portStr);
        if (roomName.isEmpty()) roomName = "DEA LAN Room";
        String roomId = "room_" + ip.replace(".", "_") + "_" + port;

        LanSessionManager.getInstance().connectAsClient(this, ip, port, roomId, roomName, password);

        String finalRoomName = roomName;
        ChatDatabase.dbExecutor.execute(() -> {
            ChatRoom room = new ChatRoom();
            room.roomId = roomId;
            room.roomName = finalRoomName;
            room.hostIp = ip;
            room.port = port;
            room.password = password;
            room.isHostedByMe = false;
            room.lastMessage = "Connected to " + ip + ":" + port;
            room.lastMessageTime = System.currentTimeMillis();
            ChatDatabase.getInstance(this).chatRoomDao().upsert(room);
        });

        Intent chatIntent = new Intent(this, ChatActivity.class);
        chatIntent.putExtra("roomId", roomId);
        chatIntent.putExtra("roomName", finalRoomName);
        chatIntent.putExtra("isHost", false);
        startActivity(chatIntent);
        finish();
    }
}
