package com.dealabs.landchat.activities;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.dealabs.landchat.R;
import com.dealabs.landchat.adapters.PrivateChatAdapter;
import com.dealabs.landchat.database.ChatDatabase;
import com.dealabs.landchat.models.Message;
import com.dealabs.landchat.models.Reaction;
import com.dealabs.landchat.models.User;
import com.dealabs.landchat.network.LanSessionManager;
import com.dealabs.landchat.network.MessageProtocol;
import com.dealabs.landchat.utils.PrefsManager;
import com.dealabs.landchat.utils.ReactionUtils;

import java.util.List;
import java.util.UUID;

public class PrivateChatActivity extends AppCompatActivity implements PrivateChatAdapter.MessageListener {

    private String peerId;
    private String peerName;
    private PrefsManager prefs;
    private ChatDatabase db;
    private PrivateChatAdapter adapter;
    private boolean isBlocked = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_private_chat);

        prefs = new PrefsManager(this);
        db = ChatDatabase.getInstance(this);

        peerId = getIntent().getStringExtra("peerId");
        peerName = getIntent().getStringExtra("peerName");
        if (peerId == null) peerId = "peer_unknown";
        if (peerName == null) peerName = "Private Peer";

        TextView tvPeerName = findViewById(R.id.tvPrivatePeerName);
        TextView tvPeerStatus = findViewById(R.id.tvPrivatePeerStatus);
        Button btnBlock = findViewById(R.id.btnBlockUser);
        RecyclerView rv = findViewById(R.id.rvPrivateMessages);
        EditText etInput = findViewById(R.id.etPrivateInput);
        ImageButton btnSend = findViewById(R.id.btnPrivateSend);

        tvPeerName.setText(peerName);
        tvPeerStatus.setText("Online");

        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new PrivateChatAdapter(this, this);
        rv.setAdapter(adapter);

        ChatDatabase.dbExecutor.execute(() -> {
            db.userDao().clearUnread(peerId);
            User peer = db.userDao().getUserById(peerId);
            if (peer != null) {
                isBlocked = peer.blocked;
                runOnUiThread(() -> {
                    btnBlock.setText(isBlocked ? "Unblock" : "Block");
                    tvPeerStatus.setText(peer.online ? "Online" : "Offline");
                });
            }
        });

        db.messageDao().getPrivateMessages(prefs.getUserId(), peerId).observe(this, list -> {
            adapter.setMessages(list);
            if (list != null && !list.isEmpty()) rv.scrollToPosition(list.size() - 1);
        });

        btnBlock.setOnClickListener(v -> {
            isBlocked = !isBlocked;
            ChatDatabase.dbExecutor.execute(() -> db.userDao().setBlocked(peerId, isBlocked));
            btnBlock.setText(isBlocked ? "Unblock" : "Block");
            Toast.makeText(this, isBlocked ? "User blocked" : "User unblocked", Toast.LENGTH_SHORT).show();
        });

        btnSend.setOnClickListener(v -> {
            if (isBlocked) {
                Toast.makeText(this, "Unblock user to send messages", Toast.LENGTH_SHORT).show();
                return;
            }
            String text = etInput.getText().toString().trim();
            if (text.isEmpty()) return;

            User me = prefs.getLocalUser();
            Message msg = new Message();
            msg.messageId = "pmsg_" + UUID.randomUUID().toString().substring(0, 8);
            msg.roomId = "priv_" + peerId;
            msg.senderId = me.userId;
            msg.senderName = me.displayName;
            msg.senderAvatarEmoji = me.avatarEmoji;
            msg.senderAvatarColor = me.avatarColor;
            msg.targetUserId = peerId;
            msg.type = Message.TYPE_PRIVATE;
            msg.content = text;
            msg.timestamp = System.currentTimeMillis();
            msg.isMine = true;
            msg.status = Message.STATUS_SENT;

            ChatDatabase.dbExecutor.execute(() -> db.messageDao().insert(msg));

            MessageProtocol.Packet p = new MessageProtocol.Packet();
            p.type = MessageProtocol.TYPE_PRIVATE_MESSAGE;
            p.roomId = msg.roomId;
            p.messageId = msg.messageId;
            p.sender = me.userId;
            p.senderName = me.displayName;
            p.avatarEmoji = me.avatarEmoji;
            p.avatarColor = me.avatarColor;
            p.targetUserId = peerId;
            p.content = text;
            p.time = msg.timestamp;
            LanSessionManager.getInstance().sendPacket(p);

            etInput.setText("");
        });
    }

    @Override
    public void onMessageLongClick(Message message, View anchorView) {
        String[] emojis = ReactionUtils.QUICK_REACTIONS;
        new AlertDialog.Builder(this)
                .setTitle("React to message")
                .setItems(emojis, (d, i) -> {
                    User me = prefs.getLocalUser();
                    String updated = ReactionUtils.toggleReaction(message.reactionsJson, emojis[i], me.userId, me.displayName);
                    ChatDatabase.dbExecutor.execute(() -> db.messageDao().updateReactions(message.messageId, updated));
                }).show();
    }

    @Override public void onReactionClick(Message message, String emoji, List<Reaction> reactors) {}
    @Override public void onImageClick(Message message) {}
    @Override public void onVoicePlayClick(Message message) {}
    @Override public void onFileClick(Message message) {}
    @Override public void onReplySwipe(Message message) {}
}
