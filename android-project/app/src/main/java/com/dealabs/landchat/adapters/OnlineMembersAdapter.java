package com.dealabs.landchat.adapters;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.dealabs.landchat.R;
import com.dealabs.landchat.models.User;
import com.dealabs.landchat.utils.TimeUtils;

import java.util.ArrayList;
import java.util.List;

public class OnlineMembersAdapter extends RecyclerView.Adapter<OnlineMembersAdapter.MemberVH> {

    public interface OnMemberClickListener {
        void onMemberClick(User user);
    }

    private final Context context;
    private final OnMemberClickListener listener;
    private List<User> members = new ArrayList<>();

    public OnlineMembersAdapter(Context context, OnMemberClickListener listener) {
        this.context = context;
        this.listener = listener;
    }

    public void setMembers(List<User> list) {
        this.members = list != null ? list : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public MemberVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_online_member, parent, false);
        return new MemberVH(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MemberVH holder, int position) {
        User u = members.get(position);
        holder.tvName.setText(u.displayName);
        holder.tvAbout.setText(u.about != null ? u.about : "DEA Labs LAN Chat");
        holder.tvStatus.setText(u.online ? "Online Now" : "Last seen " + TimeUtils.formatTime(u.lastSeen));
        holder.onlineDot.setVisibility(u.online ? View.VISIBLE : View.GONE);
        holder.tvAvatar.setText(u.avatarEmoji != null ? u.avatarEmoji : "👤");

        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.OVAL);
        try {
            bg.setColor(Color.parseColor(u.avatarColor != null ? u.avatarColor : "#128C7E"));
        } catch (Exception e) {
            bg.setColor(Color.parseColor("#128C7E"));
        }
        holder.tvAvatar.setBackground(bg);

        holder.itemView.setOnClickListener(v -> listener.onMemberClick(u));
    }

    @Override
    public int getItemCount() {
        return members.size();
    }

    static class MemberVH extends RecyclerView.ViewHolder {
        TextView tvAvatar, tvName, tvAbout, tvStatus;
        View onlineDot;

        MemberVH(@NonNull View itemView) {
            super(itemView);
            tvAvatar = itemView.findViewById(R.id.tvMemberAvatar);
            tvName = itemView.findViewById(R.id.tvMemberName);
            tvAbout = itemView.findViewById(R.id.tvMemberAbout);
            tvStatus = itemView.findViewById(R.id.tvMemberStatus);
            onlineDot = itemView.findViewById(R.id.viewOnlineDot);
        }
    }
}
