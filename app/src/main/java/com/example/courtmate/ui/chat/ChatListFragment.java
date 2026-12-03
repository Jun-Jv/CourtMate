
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
import com.example.courtmate.utils.ClubChatManager;

import java.util.ArrayList;
import java.util.List;

public class ChatListFragment extends Fragment {

    private RecyclerView rvChatGroups;
    private View tvEmptyChat;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {

        View view = inflater.inflate(
                R.layout.fragment_chat_list,
                container,
                false
        );

        rvChatGroups = view.findViewById(R.id.rvChatGroups);
        tvEmptyChat = view.findViewById(R.id.tvEmptyChat);

        rvChatGroups.setLayoutManager(
                new LinearLayoutManager(requireContext())
        );

        View cardAi = view.findViewById(R.id.cardAiAssistant);

        if (cardAi != null) {
            cardAi.setOnClickListener(v -> {

                Intent intent = new Intent(
                        requireContext(),
                        com.example.courtmate.ui.chat.ai.AiChatActivity.class
                );

                startActivity(intent);
            });
        }

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        loadChatGroups();
    }

    private void loadChatGroups() {

        List<ChatGroup> groups = new ArrayList<>();

        // Chỉ hiển thị những CLB đã nhấn Join Club Chat
        for (Club club : Club.sampleClubs()) {

            if (ClubChatManager.isJoined(
                    requireContext(),
                    club.getId()
            )) {

                groups.add(
                        new ChatGroup(
                                club.getId(),
                                club.getName(),
                                ChatGroup.TYPE_CLUB
                        )
                );
            }
        }

        rvChatGroups.setAdapter(
                new ChatGroupAdapter(
                        groups,
                        this::openGroup
                )
        );

        tvEmptyChat.setVisibility(
                groups.isEmpty() ? View.VISIBLE : View.GONE
        );
    }

    private void openGroup(ChatGroup group) {

        Intent intent = new Intent(
                requireContext(),
                ChatRoomActivity.class
        );

        intent.putExtra(
                ChatRoomActivity.EXTRA_GROUP_ID,
                group.getId()
        );

        intent.putExtra(
                ChatRoomActivity.EXTRA_GROUP_NAME,
                group.getName()
        );

        startActivity(intent);
    }
}
