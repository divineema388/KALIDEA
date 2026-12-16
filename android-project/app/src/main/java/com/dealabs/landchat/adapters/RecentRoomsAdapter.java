package com.dealabs.landchat.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.dealabs.landchat.R;
import com.dealabs.landchat.models.ChatRoom;
import com.dealabs.landchat.utils.TimeUtils;

import java.util.ArrayList;
import java.util.List;

public class RecentRoomsAdapter extends RecyclerView.Adapter<RecentRoomsAdapter.RoomVH> {

    public interface OnRoomClickListener {
        void onRoomClick(ChatRoom room);
    }

    private final Context context;
    private final OnRoomClickListener listener;
    private List<ChatRoom> rooms = new ArrayList<>();

    public RecentRoomsAdapter(Context context, OnRoomClickListener listener) {
        this.context = context;
        this.listener = listener;
    }

    public void setRooms(List<ChatRoom> list) {
        this.rooms = list != null ? list : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public RoomVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_recent_room, parent, false);
        return new RoomVH(view);
    }

    @Override
    public void onBindViewHolder(@NonNull RoomVH holder, int position) {
        ChatRoom room = rooms.get(position);
        holder.tvTitle.setText(room.roomName);
        holder.tvLastMsg.setText(room.lastMessage != null ? room.lastMessage : "Tap to open chat");
        holder.tvTime.setText(room.lastMessageTime > 0 ? TimeUtils.formatTime(room.lastMessageTime) : "");
        holder.tvIcon.setText(room.isPrivate ? "🔒" : "📡");

        if (room.unreadCount > 0) {
            holder.tvUnread.setVisibility(View.VISIBLE);
            holder.tvUnread.setText(String.valueOf(room.unreadCount));
        } else {
            holder.tvUnread.setVisibility(View.GONE);
        }

        holder.itemView.setOnClickListener(v -> listener.onRoomClick(room));
    }

    @Override
    public int getItemCount() {
        return rooms.size();
    }

    static class RoomVH extends RecyclerView.ViewHolder {
        TextView tvIcon, tvTitle, tvLastMsg, tvTime, tvUnread;
        RoomVH(@NonNull View itemView) {
            super(itemView);
            tvIcon = itemView.findViewById(R.id.tvRoomIcon);
            tvTitle = itemView.findViewById(R.id.tvRoomTitle);
            tvLastMsg = itemView.findViewById(R.id.tvRoomLastMsg);
            tvTime = itemView.findViewById(R.id.tvRoomTime);
            tvUnread = itemView.findViewById(R.id.tvRoomUnread);
        }
    }
}
