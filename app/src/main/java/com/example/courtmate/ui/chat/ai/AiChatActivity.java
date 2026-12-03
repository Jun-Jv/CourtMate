package com.example.courtmate.ui.chat.ai;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.courtmate.R;
import com.example.courtmate.ai.AiChatRepository;
import com.example.courtmate.db.AppDatabase;
import com.example.courtmate.model.AiChatMessage;
import com.example.courtmate.ui.base.BaseActivity;

import java.util.ArrayList;
import java.util.List;

public class AiChatActivity extends BaseActivity implements AiChatMessageAdapter.OnPromptClickListener {

    private AiChatRepository repository;
    private AiChatMessageAdapter adapter;
    private RecyclerView rvMessages;
    private EditText etMessage;
    private Button btnSend;

    private int activeConversationId = -1;
    private final List<AiChatMessage> currentMessages = new ArrayList<>();
    private boolean isTyping = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_ai_chat);

        View headerChat = findViewById(R.id.headerChat);
        if (headerChat != null) {
            final int baseTop = headerChat.getPaddingTop();
            ViewCompat.setOnApplyWindowInsetsListener(headerChat, (v, insets) -> {
                Insets bars = insets.getInsets(WindowInsetsCompat.Type.statusBars());
                v.setPadding(v.getPaddingLeft(), baseTop + bars.top, v.getPaddingRight(), v.getPaddingBottom());
                return insets;
            });
        }

        View bottomInputChat = findViewById(R.id.bottomInputChat);
        if (bottomInputChat != null) {
            final int baseBottom = bottomInputChat.getPaddingBottom();
            ViewCompat.setOnApplyWindowInsetsListener(bottomInputChat, (v, insets) -> {
                Insets bars = insets.getInsets(WindowInsetsCompat.Type.navigationBars() | WindowInsetsCompat.Type.ime());
                v.setPadding(v.getPaddingLeft(), v.getPaddingTop(), v.getPaddingRight(), baseBottom + bars.bottom);
                return insets;
            });
        }

        repository = new AiChatRepository(this);

        ImageButton btnBack = findViewById(R.id.btnBack);
        ImageButton btnClearHistory = findViewById(R.id.btnClearHistory);
        TextView tvRoomTitle = findViewById(R.id.tvRoomTitle);
        rvMessages = findViewById(R.id.rvMessages);
        etMessage = findViewById(R.id.etMessage);
        btnSend = findViewById(R.id.btnSend);

        tvRoomTitle.setText(R.string.ai_assistant_title);
        btnBack.setOnClickListener(v -> finish());
        btnClearHistory.setOnClickListener(v -> clearHistory());
        btnSend.setOnClickListener(v -> sendUserMessage());

        adapter = new AiChatMessageAdapter(this);
        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        layoutManager.setStackFromEnd(true);
        rvMessages.setLayoutManager(layoutManager);
        rvMessages.setAdapter(adapter);

        loadActiveConversation();
    }

    private void loadActiveConversation() {
        repository.getOrCreateActiveConversation(this, conversation -> {
            if (conversation != null) {
                activeConversationId = conversation.conversationId;
                observeMessages();
            }
        });
    }

    private void observeMessages() {
        if (activeConversationId == -1) return;
        repository.observeMessages(activeConversationId).observe(this, messages -> {
            currentMessages.clear();
            if (messages != null) {
                currentMessages.addAll(messages);
            }
            if (isTyping) {
                currentMessages.add(new AiChatMessage(AiChatMessage.SENDER_TYPING, ""));
            }
            adapter.setMessages(currentMessages);
            if (!currentMessages.isEmpty()) {
                rvMessages.scrollToPosition(currentMessages.size() - 1);
            }
        });
    }

    private void sendUserMessage() {
        String text = etMessage.getText().toString().trim();
        if (text.isEmpty() || activeConversationId == -1) {
            return;
        }

        etMessage.setText("");
        setTyping(true);

        repository.sendMessage(this, activeConversationId, text, new AiChatRepository.MessageCallback() {
            @Override
            public void onResponseReady() {
                setTyping(false);
            }

            @Override
            public void onError(String error) {
                setTyping(false);
                Toast.makeText(AiChatActivity.this, "AI error: " + error, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void setTyping(boolean typing) {
        isTyping = typing;
        if (isTyping) {
            List<AiChatMessage> list = new ArrayList<>(currentMessages);
            list.add(new AiChatMessage(AiChatMessage.SENDER_TYPING, ""));
            adapter.setMessages(list);
            if (!list.isEmpty()) {
                rvMessages.scrollToPosition(list.size() - 1);
            }
        }
    }

    private void clearHistory() {
        if (activeConversationId == -1) return;
        AppDatabase.databaseWriteExecutor.execute(() -> {
            AppDatabase db = AppDatabase.getInstance(this);
            db.aiChatMessageDao().deleteByConversation(activeConversationId);
            db.aiConversationDao().deleteById(activeConversationId);
            runOnUiThread(this::loadActiveConversation);
        });
    }

    @Override
    public void onPromptClick(String prompt) {
        if (prompt != null && !prompt.trim().isEmpty()) {
            etMessage.setText(prompt);
            sendUserMessage();
        }
    }
}
