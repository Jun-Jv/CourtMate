package com.example.courtmate.ui.chat;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.courtmate.R;
import com.example.courtmate.model.ChatGroup;
import com.example.courtmate.model.Club;
import com.example.courtmate.utils.ClubManager;

import java.util.ArrayList;
import java.util.List;

public class ChatListFragment extends Fragment {

    private RecyclerView rvChatGroups;
    private View tvEmptyChat;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_chat_list, container, false);

        rvChatGroups = view.findViewById(R.id.rvChatGroups);
        tvEmptyChat = view.findViewById(R.id.tvEmptyChat);
        rvChatGroups.setLayoutManager(new LinearLayoutManager(requireContext()));

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        // Gọi lại hàm load mỗi khi user chuyển sang tab này để cập nhật CLB mới Join
        loadChatGroups();
    }

    private void loadChatGroups() {
        List<ChatGroup> groups = new ArrayList<>();

        // Quét qua tất cả CLB, nếu đã Join thì mới thêm vào danh sách Chat
        for (Club club : Club.sampleClubs()) {
            if (ClubManager.isJoined(requireContext(), club.getId())) {
                groups.add(new ChatGroup(club.getId(), club.getName(), ChatGroup.TYPE_CLUB));
            }
        }

        rvChatGroups.setAdapter(new ChatGroupAdapter(groups, this::openGroup));

        // Nếu không có CLB nào thì hiện chữ "No chat groups yet"
        tvEmptyChat.setVisibility(groups.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void openGroup(ChatGroup group) {
        Intent intent = new Intent(requireContext(), ChatRoomActivity.class);
        intent.putExtra(ChatRoomActivity.EXTRA_GROUP_ID, group.getId());
        intent.putExtra(ChatRoomActivity.EXTRA_GROUP_NAME, group.getName());
        startActivity(intent);
    }
}