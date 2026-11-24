package com.example.courtmate.ui.chat;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.courtmate.R;
import com.example.courtmate.model.ChatGroup;

import java.util.List;
import java.util.Locale;

public class ChatGroupAdapter extends RecyclerView.Adapter<ChatGroupAdapter.GroupViewHolder> {

    public interface OnGroupClickListener {
        void onGroupClick(ChatGroup group);
    }

    private final List<ChatGroup> groups;
    private final OnGroupClickListener listener;

    public ChatGroupAdapter(List<ChatGroup> groups, OnGroupClickListener listener) {
        this.groups = groups;
        this.listener = listener;
    }

    @NonNull
    @Override
    public GroupViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_chat_group, parent, false);
        return new GroupViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull GroupViewHolder holder, int position) {
        holder.bind(groups.get(position), listener);
    }

    @Override
    public int getItemCount() {
        return groups.size();
    }

    static class GroupViewHolder extends RecyclerView.ViewHolder {

        private final TextView tvGroupIcon;
        private final TextView tvGroupName;
        private final TextView tvGroupType;

        GroupViewHolder(@NonNull View itemView) {
            super(itemView);
            tvGroupIcon = itemView.findViewById(R.id.tvGroupIcon);
            tvGroupName = itemView.findViewById(R.id.tvGroupName);
            tvGroupType = itemView.findViewById(R.id.tvGroupType);
        }

        void bind(ChatGroup group, OnGroupClickListener listener) {
            String name = group.getName() != null ? group.getName() : "";
            tvGroupIcon.setText(name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase(Locale.getDefault()));
            tvGroupName.setText(name);
            tvGroupType.setText(ChatGroup.TYPE_CLUB.equals(group.getType())
                    ? R.string.group_type_club
                    : R.string.group_type_court);

            itemView.setOnClickListener(v -> listener.onGroupClick(group));
        }
    }
}