package com.dealabs.landchat.activities;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.MediaPlayer;
import android.media.MediaRecorder;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Base64;
import android.view.MotionEvent;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.dealabs.landchat.R;
import com.dealabs.landchat.adapters.MessageAdapter;
import com.dealabs.landchat.adapters.OnlineMembersAdapter;
import com.dealabs.landchat.database.ChatDatabase;
import com.dealabs.landchat.models.Message;
import com.dealabs.landchat.models.Reaction;
import com.dealabs.landchat.models.User;
import com.dealabs.landchat.network.LanSessionManager;
import com.dealabs.landchat.network.MessageProtocol;
import com.dealabs.landchat.utils.PrefsManager;
import com.dealabs.landchat.utils.ReactionUtils;
import com.google.android.material.bottomsheet.BottomSheetDialog;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class ChatActivity extends AppCompatActivity implements MessageAdapter.MessageListener {

    private String roomId;
    private String roomName;
    private PrefsManager prefs;
    private ChatDatabase db;
    private MessageAdapter adapter;
    private RecyclerView rvMessages;
    private EditText etMessage, etSearch;
    private LinearLayout searchBar, replyPreviewBar, pinnedBanner;
    private TextView tvOnlineCount, tvTypingIndicator, tvReplyPreviewTitle, tvReplyPreviewBody, tvPinnedText;
    private Message replyingToMessage = null;
    private Message editingMessage = null;

    private MediaRecorder voiceRecorder;
    private String currentVoicePath;
    private long voiceStartTime;

    private final ActivityResultLauncher<String> imagePicker = registerForActivityResult(
            new ActivityResultContracts.GetContent(),
            uri -> {
                if (uri != null) handleSelectedImage(uri);
            }
    );

    private final ActivityResultLauncher<String> filePicker = registerForActivityResult(
            new ActivityResultContracts.GetContent(),
            uri -> {
                if (uri != null) handleSelectedFile(uri);
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);

        prefs = new PrefsManager(this);
        db = ChatDatabase.getInstance(this);
        roomId = getIntent().getStringExtra("roomId");
        roomName = getIntent().getStringExtra("roomName");
        if (roomId == null) roomId = "default_room";
        if (roomName == null) roomName = "DEA LAN Chat";

        TextView tvRoomTitle = findViewById(R.id.tvChatRoomTitle);
        tvRoomTitle.setText(roomName);
        tvOnlineCount = findViewById(R.id.tvOnlineCount);
        tvTypingIndicator = findViewById(R.id.tvTypingIndicator);

        searchBar = findViewById(R.id.searchBarContainer);
        etSearch = findViewById(R.id.etSearchMessages);
        replyPreviewBar = findViewById(R.id.replyPreviewContainer);
        tvReplyPreviewTitle = findViewById(R.id.tvReplyPreviewSender);
        tvReplyPreviewBody = findViewById(R.id.tvReplyPreviewText);
        pinnedBanner = findViewById(R.id.pinnedMessageBanner);
        tvPinnedText = findViewById(R.id.tvPinnedText);

        rvMessages = findViewById(R.id.rvChatMessages);
        etMessage = findViewById(R.id.etMessageInput);
        ImageButton btnSend = findViewById(R.id.btnSendMessage);
        ImageButton btnMic = findViewById(R.id.btnVoiceNote);
        ImageButton btnAttach = findViewById(R.id.btnAttach);
        ImageButton btnEmoji = findViewById(R.id.btnEmojiPicker);
        ImageButton btnMembers = findViewById(R.id.btnOnlineMembers);
        ImageButton btnSearch = findViewById(R.id.btnSearchChat);
        ImageButton btnSettings = findViewById(R.id.btnChatSettings);
        ImageButton btnCancelReply = findViewById(R.id.btnCancelReply);

        applyChatAppearance();

        rvMessages.setLayoutManager(new LinearLayoutManager(this));
        adapter = new MessageAdapter(this, this);
        rvMessages.setAdapter(adapter);

        // Swipe right to reply
        new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.RIGHT) {
            @Override
            public boolean onMove(@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder vh, @NonNull RecyclerView.ViewHolder target) {
                return false;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                int pos = viewHolder.getAdapterPosition();
                Message msg = adapter.getMessageAt(pos);
                adapter.notifyItemChanged(pos);
                onReplySwipe(msg);
            }
        }).attachToRecyclerView(rvMessages);

        db.messageDao().getMessagesForRoom(roomId).observe(this, list -> {
            adapter.setMessages(list);
            if (list != null && !list.isEmpty()) {
                rvMessages.scrollToPosition(list.size() - 1);
            }
        });

        db.messageDao().getPinnedMessage(roomId).observe(this, pinned -> {
            if (pinned != null) {
                pinnedBanner.setVisibility(View.VISIBLE);
                tvPinnedText.setText("📌 " + pinned.senderName + ": " + pinned.content);
            } else {
                pinnedBanner.setVisibility(View.GONE);
            }
        });

        btnSend.setOnClickListener(v -> sendTextMessage());
        btnCancelReply.setOnClickListener(v -> {
            replyingToMessage = null;
            editingMessage = null;
            replyPreviewBar.setVisibility(View.GONE);
        });

        btnMembers.setOnClickListener(v -> showOnlineMembersSheet());
        btnSettings.setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));
        btnSearch.setOnClickListener(v -> searchBar.setVisibility(
                searchBar.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE));

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                String q = s.toString().trim();
                ChatDatabase.dbExecutor.execute(() -> {
                    List<Message> results = q.isEmpty()
                            ? db.messageDao().getMessagesForRoomSync(roomId)
                            : db.messageDao().searchInRoom(roomId, q);
                    runOnUiThread(() -> adapter.setMessages(results));
                });
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        etMessage.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (prefs.isShowTypingIndicator()) {
                    MessageProtocol.Packet p = new MessageProtocol.Packet();
                    p.type = MessageProtocol.TYPE_TYPING;
                    p.sender = prefs.getUserId();
                    p.senderName = prefs.getLocalUser().displayName;
                    p.typing = s.length() > 0;
                    LanSessionManager.getInstance().sendPacket(p);
                }
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        btnAttach.setOnClickListener(v -> showAttachOptions());
        btnEmoji.setOnClickListener(v -> showEmojiAndStickerDialog());

        btnMic.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                startVoiceRecording();
                return true;
            } else if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) {
                boolean cancelled = event.getX() < -80;
                stopVoiceRecording(cancelled);
                return true;
            }
            return false;
        });

        LanSessionManager.getInstance().setListener(new LanSessionManager.SessionListener() {
            @Override
            public void onConnectionStateChanged(String stateLabel, boolean connected) {
                runOnUiThread(() -> tvOnlineCount.setText(stateLabel));
            }

            @Override
            public void onUserListUpdated(List<User> users) {
                runOnUiThread(() -> tvOnlineCount.setText(users.size() + " online"));
            }

            @Override
            public void onTypingChanged(String userId, String userName, boolean typing, boolean isPrivate) {
                if (isPrivate) return;
                runOnUiThread(() -> {
                    tvTypingIndicator.setVisibility(typing ? View.VISIBLE : View.GONE);
                    tvTypingIndicator.setText(userName + " is typing...");
                });
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        LanSessionManager.getInstance().setAppInForeground(true);
        applyChatAppearance();
    }

    @Override
    protected void onPause() {
        super.onPause();
        LanSessionManager.getInstance().setAppInForeground(false);
    }

    private void applyChatAppearance() {
        View root = findViewById(R.id.chatRootBackground);
        if (prefs.isDarkMode()) {
            root.setBackgroundColor(0xFF0B141A);
        } else {
            int wp = prefs.getWallpaperIndex();
            int[] colors = {0xFFEFEAE2, 0xFFE3EFE8, 0xFFEDE9FE, 0xFFF0F9FF, 0xFFFAF9F6};
            root.setBackgroundColor(colors[wp % colors.length]);
        }
    }

    private void sendTextMessage() {
        String text = etMessage.getText().toString().trim();
        if (text.isEmpty()) return;

        if (editingMessage != null) {
            MessageProtocol.Packet edit = new MessageProtocol.Packet();
            edit.type = MessageProtocol.TYPE_EDIT;
            edit.messageId = editingMessage.messageId;
            edit.content = text;
            LanSessionManager.getInstance().sendPacket(edit);
            String targetId = editingMessage.messageId;
            ChatDatabase.dbExecutor.execute(() -> db.messageDao().editMessage(targetId, text));
            editingMessage = null;
            replyPreviewBar.setVisibility(View.GONE);
            etMessage.setText("");
            return;
        }

        User me = prefs.getLocalUser();
        Message msg = new Message();
        msg.messageId = "msg_" + UUID.randomUUID().toString().substring(0, 8);
        msg.roomId = roomId;
        msg.senderId = me.userId;
        msg.senderName = me.displayName;
        msg.senderAvatarEmoji = me.avatarEmoji;
        msg.senderAvatarColor = me.avatarColor;
        msg.type = Message.TYPE_TEXT;
        msg.content = text;
        msg.timestamp = System.currentTimeMillis();
        msg.isMine = true;
        msg.status = Message.STATUS_SENT;
        if (replyingToMessage != null) {
            msg.replyToId = replyingToMessage.messageId;
            msg.replyToSender = replyingToMessage.senderName;
            msg.replyToContent = replyingToMessage.content;
        }

        ChatDatabase.dbExecutor.execute(() -> db.messageDao().insert(msg));

        MessageProtocol.Packet p = buildBasePacket(msg);
        LanSessionManager.getInstance().sendPacket(p);

        etMessage.setText("");
        replyingToMessage = null;
        replyPreviewBar.setVisibility(View.GONE);
    }

    private MessageProtocol.Packet buildBasePacket(Message m) {
        MessageProtocol.Packet p = new MessageProtocol.Packet();
        p.type = m.type;
        p.roomId = m.roomId;
        p.messageId = m.messageId;
        p.sender = m.senderId;
        p.senderName = m.senderName;
        p.avatarEmoji = m.senderAvatarEmoji;
        p.avatarColor = m.senderAvatarColor;
        p.content = m.content;
        p.mediaBase64 = m.mediaBase64;
        p.fileName = m.fileName;
        p.fileSizeBytes = m.fileSizeBytes;
        p.voiceDurationMs = m.voiceDurationMs;
        p.time = m.timestamp;
        p.replyTo = m.replyToId;
        p.replyToSender = m.replyToSender;
        p.replyToContent = m.replyToContent;
        return p;
    }

    private void showAttachOptions() {
        String[] options = {"Send Image from Gallery", "Send Document / File over LAN"};
        new AlertDialog.Builder(this)
                .setTitle("Share via LAN")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) imagePicker.launch("image/*");
                    else filePicker.launch("*/*");
                }).show();
    }

    private void handleSelectedImage(Uri uri) {
        try {
            InputStream is = getContentResolver().openInputStream(uri);
            Bitmap bmp = BitmapFactory.decodeStream(is);
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            bmp.compress(Bitmap.CompressFormat.JPEG, 60, baos);
            String b64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP);

            EditText captionInput = new EditText(this);
            captionInput.setHint("Add a caption (optional)");
            new AlertDialog.Builder(this)
                    .setTitle("Send Image")
                    .setView(captionInput)
                    .setPositiveButton("Send", (d, w) -> {
                        User me = prefs.getLocalUser();
                        Message msg = new Message();
                        msg.messageId = "img_" + UUID.randomUUID().toString().substring(0, 8);
                        msg.roomId = roomId;
                        msg.senderId = me.userId;
                        msg.senderName = me.displayName;
                        msg.senderAvatarEmoji = me.avatarEmoji;
                        msg.senderAvatarColor = me.avatarColor;
                        msg.type = Message.TYPE_IMAGE;
                        msg.mediaBase64 = b64;
                        msg.content = captionInput.getText().toString().trim();
                        msg.timestamp = System.currentTimeMillis();
                        msg.isMine = true;
                        msg.status = Message.STATUS_SENT;
                        ChatDatabase.dbExecutor.execute(() -> db.messageDao().insert(msg));
                        LanSessionManager.getInstance().sendPacket(buildBasePacket(msg));
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        } catch (Exception e) {
            Toast.makeText(this, "Unable to read image", Toast.LENGTH_SHORT).show();
        }
    }

    private void handleSelectedFile(Uri uri) {
        try {
            InputStream is = getContentResolver().openInputStream(uri);
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = is.read(buf)) > 0) baos.write(buf, 0, n);
            String b64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP);

            User me = prefs.getLocalUser();
            Message msg = new Message();
            msg.messageId = "file_" + UUID.randomUUID().toString().substring(0, 8);
            msg.roomId = roomId;
            msg.senderId = me.userId;
            msg.senderName = me.displayName;
            msg.senderAvatarEmoji = me.avatarEmoji;
            msg.senderAvatarColor = me.avatarColor;
            msg.type = Message.TYPE_FILE;
            msg.fileName = uri.getLastPathSegment();
            msg.fileSizeBytes = baos.size();
            msg.mediaBase64 = b64;
            msg.content = "Sent a file";
            msg.timestamp = System.currentTimeMillis();
            msg.isMine = true;
            msg.status = Message.STATUS_SENT;
            ChatDatabase.dbExecutor.execute(() -> db.messageDao().insert(msg));
            LanSessionManager.getInstance().sendPacket(buildBasePacket(msg));
        } catch (Exception e) {
            Toast.makeText(this, "Unable to send file", Toast.LENGTH_SHORT).show();
        }
    }

    private void startVoiceRecording() {
        try {
            currentVoicePath = new File(getCacheDir(), "voice_" + System.currentTimeMillis() + ".m4a").getAbsolutePath();
            voiceRecorder = new MediaRecorder();
            voiceRecorder.setAudioSource(MediaRecorder.AudioSource.MIC);
            voiceRecorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
            voiceRecorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
            voiceRecorder.setOutputFile(currentVoicePath);
            voiceRecorder.prepare();
            voiceRecorder.start();
            voiceStartTime = System.currentTimeMillis();
            Toast.makeText(this, "Recording... Swipe left to cancel", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            voiceRecorder = null;
        }
    }

    private void stopVoiceRecording(boolean cancelled) {
        if (voiceRecorder == null) return;
        try {
            voiceRecorder.stop();
            voiceRecorder.release();
        } catch (Exception ignored) {}
        voiceRecorder = null;

        if (cancelled) {
            Toast.makeText(this, "Voice note cancelled", Toast.LENGTH_SHORT).show();
            return;
        }

        long duration = System.currentTimeMillis() - voiceStartTime;
        try (FileInputStream fis = new FileInputStream(currentVoicePath)) {
            byte[] bytes = new byte[(int) new File(currentVoicePath).length()];
            fis.read(bytes);
            String b64 = Base64.encodeToString(bytes, Base64.NO_WRAP);

            User me = prefs.getLocalUser();
            Message msg = new Message();
            msg.messageId = "aud_" + UUID.randomUUID().toString().substring(0, 8);
            msg.roomId = roomId;
            msg.senderId = me.userId;
            msg.senderName = me.displayName;
            msg.senderAvatarEmoji = me.avatarEmoji;
            msg.senderAvatarColor = me.avatarColor;
            msg.type = Message.TYPE_VOICE;
            msg.voiceDurationMs = duration;
            msg.mediaBase64 = b64;
            msg.content = "Voice message";
            msg.timestamp = System.currentTimeMillis();
            msg.isMine = true;
            msg.status = Message.STATUS_SENT;
            ChatDatabase.dbExecutor.execute(() -> db.messageDao().insert(msg));
            LanSessionManager.getInstance().sendPacket(buildBasePacket(msg));
        } catch (Exception ignored) {}
    }

    private void showEmojiAndStickerDialog() {
        String[] stickers = {"👋 Hello!", "🔥 On Fire!", "📡 LAN Connected", "🎉 Nice!", "👍 Got it", "❤️ Thanks!"};
        new AlertDialog.Builder(this)
                .setTitle("Quick Stickers & Emojis")
                .setItems(stickers, (d, idx) -> {
                    etMessage.append(stickers[idx] + " ");
                }).show();
    }

    private void showOnlineMembersSheet() {
        BottomSheetDialog sheet = new BottomSheetDialog(this);
        View view = getLayoutInflater().inflate(R.layout.bottom_sheet_online_members, null);
        RecyclerView rv = view.findViewById(R.id.rvOnlineMembers);
        rv.setLayoutManager(new LinearLayoutManager(this));
        OnlineMembersAdapter membersAdapter = new OnlineMembersAdapter(this, user -> {
            sheet.dismiss();
            if (user.userId.equals(prefs.getUserId())) return;
            Intent intent = new Intent(this, PrivateChatActivity.class);
            intent.putExtra("peerId", user.userId);
            intent.putExtra("peerName", user.displayName);
            startActivity(intent);
        });
        rv.setAdapter(membersAdapter);
        membersAdapter.setMembers(LanSessionManager.getInstance().getOnlineUsers());
        sheet.setContentView(view);
        sheet.show();
    }

    @Override
    public void onMessageLongClick(Message message, View anchorView) {
        BottomSheetDialog sheet = new BottomSheetDialog(this);
        View view = getLayoutInflater().inflate(R.layout.bottom_sheet_reactions, null);
        LinearLayout emojiRow = view.findViewById(R.id.llQuickReactions);
        for (String emoji : ReactionUtils.QUICK_REACTIONS) {
            TextView tv = new TextView(this);
            tv.setText(emoji);
            tv.setTextSize(26f);
            tv.setPadding(16, 12, 16, 12);
            tv.setOnClickListener(v -> {
                toggleReaction(message, emoji);
                sheet.dismiss();
            });
            emojiRow.addView(tv);
        }

        view.findViewById(R.id.actionReply).setOnClickListener(v -> { sheet.dismiss(); onReplySwipe(message); });
        view.findViewById(R.id.actionCopy).setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("DEA Chat", message.content));
            Toast.makeText(this, "Copied", Toast.LENGTH_SHORT).show();
            sheet.dismiss();
        });
        view.findViewById(R.id.actionPin).setOnClickListener(v -> {
            boolean nextPin = !message.pinned;
            ChatDatabase.dbExecutor.execute(() -> db.messageDao().setPinned(message.messageId, nextPin));
            MessageProtocol.Packet pin = new MessageProtocol.Packet();
            pin.type = MessageProtocol.TYPE_PIN;
            pin.messageId = message.messageId;
            pin.pinned = nextPin;
            LanSessionManager.getInstance().sendPacket(pin);
            sheet.dismiss();
        });
        view.findViewById(R.id.actionEdit).setOnClickListener(v -> {
            sheet.dismiss();
            if (!message.isMine) return;
            editingMessage = message;
            etMessage.setText(message.content);
            replyPreviewBar.setVisibility(View.VISIBLE);
            tvReplyPreviewTitle.setText("Editing message");
            tvReplyPreviewBody.setText(message.content);
        });
        view.findViewById(R.id.actionForward).setOnClickListener(v -> {
            sheet.dismiss();
            showForwardDialog(message);
        });
        view.findViewById(R.id.actionDeleteMe).setOnClickListener(v -> {
            ChatDatabase.dbExecutor.execute(() -> db.messageDao().deleteForMe(message.messageId));
            sheet.dismiss();
        });
        view.findViewById(R.id.actionDeleteAll).setOnClickListener(v -> {
            if (message.isMine) {
                ChatDatabase.dbExecutor.execute(() -> db.messageDao().deleteForEveryone(message.messageId));
                MessageProtocol.Packet del = new MessageProtocol.Packet();
                del.type = MessageProtocol.TYPE_DELETE;
                del.messageId = message.messageId;
                LanSessionManager.getInstance().sendPacket(del);
            }
            sheet.dismiss();
        });

        sheet.setContentView(view);
        sheet.show();
    }

    private void toggleReaction(Message message, String emoji) {
        User me = prefs.getLocalUser();
        String updated = ReactionUtils.toggleReaction(message.reactionsJson, emoji, me.userId, me.displayName);
        ChatDatabase.dbExecutor.execute(() -> db.messageDao().updateReactions(message.messageId, updated));
        MessageProtocol.Packet p = new MessageProtocol.Packet();
        p.type = MessageProtocol.TYPE_REACTION;
        p.messageId = message.messageId;
        p.sender = me.userId;
        p.senderName = me.displayName;
        p.reactionEmoji = emoji;
        LanSessionManager.getInstance().sendPacket(p);
    }

    private void showForwardDialog(Message message) {
        List<User> peers = LanSessionManager.getInstance().getOnlineUsers();
        List<String> labels = new ArrayList<>();
        List<User> targets = new ArrayList<>();
        for (User u : peers) {
            if (!u.userId.equals(prefs.getUserId())) {
                labels.add(u.avatarEmoji + " " + u.displayName);
                targets.add(u);
            }
        }
        if (labels.isEmpty()) {
            Toast.makeText(this, "No other online members to forward to", Toast.LENGTH_SHORT).show();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Forward to Private Chat")
                .setItems(labels.toArray(new String[0]), (d, which) -> {
                    User target = targets.get(which);
                    User me = prefs.getLocalUser();
                    Message fwd = new Message();
                    fwd.messageId = "fwd_" + UUID.randomUUID().toString().substring(0, 8);
                    fwd.roomId = "priv_" + target.userId;
                    fwd.senderId = me.userId;
                    fwd.senderName = me.displayName;
                    fwd.targetUserId = target.userId;
                    fwd.type = Message.TYPE_PRIVATE;
                    fwd.content = "↪ Forwarded: " + message.content;
                    fwd.timestamp = System.currentTimeMillis();
                    fwd.isMine = true;
                    fwd.status = Message.STATUS_SENT;
                    ChatDatabase.dbExecutor.execute(() -> db.messageDao().insert(fwd));
                    MessageProtocol.Packet p = buildBasePacket(fwd);
                    p.targetUserId = target.userId;
                    LanSessionManager.getInstance().sendPacket(p);
                    Toast.makeText(this, "Forwarded to " + target.displayName, Toast.LENGTH_SHORT).show();
                }).show();
    }

    @Override
    public void onReactionClick(Message message, String emoji, List<Reaction> reactors) {
        StringBuilder sb = new StringBuilder();
        for (Reaction r : reactors) {
            sb.append(r.emoji).append("  ").append(r.userName).append("\n");
        }
        new AlertDialog.Builder(this)
                .setTitle("Reactions (" + reactors.size() + ")")
                .setMessage(sb.toString().trim())
                .setPositiveButton("Toggle Mine", (d, w) -> toggleReaction(message, emoji))
                .setNegativeButton("Close", null)
                .show();
    }

    @Override
    public void onImageClick(Message message) {
        if (message.mediaBase64 == null) return;
        byte[] decoded = Base64.decode(message.mediaBase64, Base64.DEFAULT);
        Bitmap bmp = BitmapFactory.decodeByteArray(decoded, 0, decoded.length);
        ImageView iv = new ImageView(this);
        iv.setImageBitmap(bmp);
        iv.setAdjustViewBounds(true);
        new AlertDialog.Builder(this).setView(iv).setPositiveButton("Close", null).show();
    }

    @Override
    public void onVoicePlayClick(Message message) {
        if (message.mediaBase64 == null) return;
        try {
            byte[] bytes = Base64.decode(message.mediaBase64, Base64.DEFAULT);
            File temp = new File(getCacheDir(), "play_" + message.messageId + ".m4a");
            try (FileOutputStream fos = new FileOutputStream(temp)) { fos.write(bytes); }
            MediaPlayer mp = new MediaPlayer();
            mp.setDataSource(temp.getAbsolutePath());
            mp.prepare();
            mp.start();
            Toast.makeText(this, "Playing voice note...", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, "Cannot play voice note", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onFileClick(Message message) {
        Toast.makeText(this, "File received: " + message.fileName, Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onReplySwipe(Message message) {
        replyingToMessage = message;
        replyPreviewBar.setVisibility(View.VISIBLE);
        tvReplyPreviewTitle.setText("Replying to " + message.senderName);
        tvReplyPreviewBody.setText(message.content);
    }
}
