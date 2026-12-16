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

import java.util.ArrayList;
import java.util.List;

public class UsersAdapter extends RecyclerView.Adapter<UsersAdapter.UserVH> {

    private final Context context;
    private List<User> users = new ArrayList<>();

    public UsersAdapter(Context context) {
        this.context = context;
    }

    public void setUsers(List<User> list) {
        this.users = list != null ? list : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public UserVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_user, parent, false);
        return new UserVH(view);
    }

    @Override
    public void onBindViewHolder(@NonNull UserVH holder, int position) {
        User u = users.get(position);
        holder.tvName.setText(u.displayName);
        holder.tvIp.setText(u.ipAddress != null ? u.ipAddress : "Host Device");
        holder.tvAvatar.setText(u.avatarEmoji != null ? u.avatarEmoji : "👤");
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.OVAL);
        try {
            bg.setColor(Color.parseColor(u.avatarColor != null ? u.avatarColor : "#128C7E"));
        } catch (Exception e) {
            bg.setColor(Color.parseColor("#128C7E"));
        }
        holder.tvAvatar.setBackground(bg);
    }

    @Override
    public int getItemCount() {
        return users.size();
    }

    static class UserVH extends RecyclerView.ViewHolder {
        TextView tvAvatar, tvName, tvIp;
        UserVH(@NonNull View itemView) {
            super(itemView);
            tvAvatar = itemView.findViewById(R.id.tvUserAvatar);
            tvName = itemView.findViewById(R.id.tvUserName);
            tvIp = itemView.findViewById(R.id.tvUserIp);
        }
    }
}
