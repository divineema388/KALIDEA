package com.dealabs.landchat.adapters;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.util.Base64;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.dealabs.landchat.R;
import com.dealabs.landchat.models.Message;
import com.dealabs.landchat.models.Reaction;
import com.dealabs.landchat.utils.PrefsManager;
import com.dealabs.landchat.utils.ReactionUtils;
import com.dealabs.landchat.utils.TimeUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class MessageAdapter extends RecyclerView.Adapter<MessageAdapter.MessageVH> {

    public interface MessageListener {
        void onMessageLongClick(Message message, View anchorView);
        void onReactionClick(Message message, String emoji, List<Reaction> reactors);
        void onImageClick(Message message);
        void onVoicePlayClick(Message message);
        void onFileClick(Message message);
        void onReplySwipe(Message message);
    }

    private final Context context;
    private final PrefsManager prefs;
    private final MessageListener listener;
    private List<Message> messages = new ArrayList<>();

    public MessageAdapter(Context context, MessageListener listener) {
        this.context = context;
        this.prefs = new PrefsManager(context);
        this.listener = listener;
    }

    public void setMessages(List<Message> list) {
        this.messages = list != null ? list : new ArrayList<>();
        notifyDataSetChanged();
    }

    public Message getMessageAt(int position) {
        return messages.get(position);
    }

    @NonNull
    @Override
    public MessageVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_message, parent, false);
        return new MessageVH(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MessageVH holder, int position) {
        Message msg = messages.get(position);

        // Date Separator ("Today", "Yesterday", Date)
        boolean showDate = position == 0 || !TimeUtils.isSameDay(messages.get(position - 1).timestamp, msg.timestamp);
        if (showDate) {
            holder.tvDateSeparator.setVisibility(View.VISIBLE);
            holder.tvDateSeparator.setText(TimeUtils.getDateSeparatorLabel(msg.timestamp));
        } else {
            holder.tvDateSeparator.setVisibility(View.GONE);
        }

        // System message pill ("User joined", "User left")
        if (Message.TYPE_SYSTEM.equals(msg.type)) {
            holder.tvSystemPill.setVisibility(View.VISIBLE);
            holder.tvSystemPill.setText(msg.content);
            holder.bubbleWrapper.setVisibility(View.GONE);
            return;
        }

        holder.tvSystemPill.setVisibility(View.GONE);
        holder.bubbleWrapper.setVisibility(View.VISIBLE);

        // Alignment & Bubble Theme
        boolean dark = prefs.isDarkMode();
        LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) holder.bubbleCard.getLayoutParams();
        if (msg.isMine) {
            holder.bubbleWrapper.setGravity(Gravity.END);
            params.gravity = Gravity.END;
            holder.bubbleCard.setBackgroundResource(dark ? R.drawable.bg_bubble_sent_dark : R.drawable.bg_bubble_sent);
            holder.tvSenderName.setVisibility(View.GONE);
            holder.tvAvatar.setVisibility(View.GONE);
        } else {
            holder.bubbleWrapper.setGravity(Gravity.START);
            params.gravity = Gravity.START;
            holder.bubbleCard.setBackgroundResource(dark ? R.drawable.bg_bubble_received_dark : R.drawable.bg_bubble_received);
            holder.tvSenderName.setVisibility(View.VISIBLE);
            holder.tvSenderName.setText(msg.senderName);
            holder.tvAvatar.setVisibility(View.VISIBLE);
            holder.tvAvatar.setText(msg.senderAvatarEmoji != null ? msg.senderAvatarEmoji : "👤");
            try {
                holder.tvSenderName.setTextColor(Color.parseColor(msg.senderAvatarColor != null ? msg.senderAvatarColor : "#128C7E"));
            } catch (Exception ignored) {}
        }
        holder.bubbleCard.setLayoutParams(params);

        // Font size preference
        float textSp = 15f;
        String fontSize = prefs.getFontSize();
        if ("small".equals(fontSize)) textSp = 13f;
        else if ("large".equals(fontSize)) textSp = 18f;
        holder.tvMessageBody.setTextSize(textSp);

        // Reply quote block
        if (msg.replyToId != null && !msg.replyToId.isEmpty()) {
            holder.replyContainer.setVisibility(View.VISIBLE);
            holder.tvReplySender.setText(msg.replyToSender);
            holder.tvReplyContent.setText(msg.replyToContent);
        } else {
            holder.replyContainer.setVisibility(View.GONE);
        }

        // Deleted / Edited / Media content
        holder.ivImageAttachment.setVisibility(View.GONE);
        holder.voiceContainer.setVisibility(View.GONE);
        holder.fileContainer.setVisibility(View.GONE);

        if (msg.deletedForEveryone) {
            holder.tvMessageBody.setVisibility(View.VISIBLE);
            holder.tvMessageBody.setText("🚫 This message was deleted");
        } else if (Message.TYPE_IMAGE.equals(msg.type) && msg.mediaBase64 != null) {
            holder.ivImageAttachment.setVisibility(View.VISIBLE);
            byte[] decoded = Base64.decode(msg.mediaBase64, Base64.DEFAULT);
            Bitmap bmp = BitmapFactory.decodeByteArray(decoded, 0, decoded.length);
            holder.ivImageAttachment.setImageBitmap(bmp);
            holder.ivImageAttachment.setOnClickListener(v -> listener.onImageClick(msg));
            if (msg.content != null && !msg.content.isEmpty()) {
                holder.tvMessageBody.setVisibility(View.VISIBLE);
                holder.tvMessageBody.setText(msg.content);
            } else {
                holder.tvMessageBody.setVisibility(View.GONE);
            }
        } else if (Message.TYPE_VOICE.equals(msg.type)) {
            holder.voiceContainer.setVisibility(View.VISIBLE);
            holder.tvMessageBody.setVisibility(View.GONE);
            holder.tvVoiceDuration.setText(TimeUtils.formatDuration(msg.voiceDurationMs));
            holder.voiceContainer.setOnClickListener(v -> listener.onVoicePlayClick(msg));
        } else if (Message.TYPE_FILE.equals(msg.type)) {
            holder.fileContainer.setVisibility(View.VISIBLE);
            holder.tvMessageBody.setVisibility(View.GONE);
            holder.tvFileName.setText(msg.fileName != null ? msg.fileName : "LAN Attachment");
            holder.fileContainer.setOnClickListener(v -> listener.onFileClick(msg));
        } else {
            holder.tvMessageBody.setVisibility(View.VISIBLE);
            holder.tvMessageBody.setText(msg.content);
        }

        // Edited label & Time
        holder.tvEdited.setVisibility(msg.edited && !msg.deletedForEveryone ? View.VISIBLE : View.GONE);
        if (prefs.isShowTime()) {
            holder.tvTime.setVisibility(View.VISIBLE);
            holder.tvTime.setText(TimeUtils.formatTime(msg.timestamp));
        } else {
            holder.tvTime.setVisibility(View.GONE);
        }

        // Status Ticks (clock / 1 tick / 2 ticks / blue ticks)
        if (msg.isMine) {
            holder.ivStatusTick.setVisibility(View.VISIBLE);
            if (msg.status == Message.STATUS_SENDING) {
                holder.ivStatusTick.setImageResource(R.drawable.ic_clock);
            } else if (msg.status == Message.STATUS_SENT) {
                holder.ivStatusTick.setImageResource(R.drawable.ic_tick_single);
            } else if (msg.status == Message.STATUS_DELIVERED) {
                holder.ivStatusTick.setImageResource(R.drawable.ic_tick_double);
            } else {
                holder.ivStatusTick.setImageResource(prefs.isReadReceiptsEnabled() ? R.drawable.ic_tick_seen : R.drawable.ic_tick_double);
            }
        } else {
            holder.ivStatusTick.setVisibility(View.GONE);
        }

        // Reactions bar
        holder.reactionsContainer.removeAllViews();
        Map<String, List<Reaction>> grouped = ReactionUtils.groupByEmoji(msg.reactionsJson);
        if (grouped.isEmpty()) {
            holder.reactionsContainer.setVisibility(View.GONE);
        } else {
            holder.reactionsContainer.setVisibility(View.VISIBLE);
            for (Map.Entry<String, List<Reaction>> entry : grouped.entrySet()) {
                TextView badge = new TextView(context);
                badge.setText(entry.getKey() + " " + entry.getValue().size());
                badge.setTextSize(12f);
                badge.setPadding(14, 4, 14, 4);
                badge.setBackgroundResource(R.drawable.bg_system_pill);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.setMarginEnd(6);
                badge.setLayoutParams(lp);
                badge.setOnClickListener(v -> listener.onReactionClick(msg, entry.getKey(), entry.getValue()));
                holder.reactionsContainer.addView(badge);
            }
        }

        holder.bubbleCard.setOnLongClickListener(v -> {
            listener.onMessageLongClick(msg, v);
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return messages.size();
    }

    static class MessageVH extends RecyclerView.ViewHolder {
        TextView tvDateSeparator, tvSystemPill, tvAvatar, tvSenderName, tvMessageBody, tvTime, tvEdited;
        TextView tvReplySender, tvReplyContent, tvVoiceDuration, tvFileName;
        ImageView ivStatusTick, ivImageAttachment;
        LinearLayout bubbleWrapper, bubbleCard, replyContainer, voiceContainer, fileContainer, reactionsContainer;

        MessageVH(@NonNull View itemView) {
            super(itemView);
            tvDateSeparator = itemView.findViewById(R.id.tvDateSeparator);
            tvSystemPill = itemView.findViewById(R.id.tvSystemPill);
            bubbleWrapper = itemView.findViewById(R.id.bubbleWrapper);
            bubbleCard = itemView.findViewById(R.id.bubbleCard);
            tvAvatar = itemView.findViewById(R.id.tvAvatar);
            tvSenderName = itemView.findViewById(R.id.tvSenderName);
            replyContainer = itemView.findViewById(R.id.replyContainer);
            tvReplySender = itemView.findViewById(R.id.tvReplySender);
            tvReplyContent = itemView.findViewById(R.id.tvReplyContent);
            ivImageAttachment = itemView.findViewById(R.id.ivImageAttachment);
            voiceContainer = itemView.findViewById(R.id.voiceContainer);
            tvVoiceDuration = itemView.findViewById(R.id.tvVoiceDuration);
            fileContainer = itemView.findViewById(R.id.fileContainer);
            tvFileName = itemView.findViewById(R.id.tvFileName);
            tvMessageBody = itemView.findViewById(R.id.tvMessageBody);
            tvEdited = itemView.findViewById(R.id.tvEdited);
            tvTime = itemView.findViewById(R.id.tvTime);
            ivStatusTick = itemView.findViewById(R.id.ivStatusTick);
            reactionsContainer = itemView.findViewById(R.id.reactionsContainer);
        }
    }
}
