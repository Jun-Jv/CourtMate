package com.example.courtmate.ui.chat;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.courtmate.R;
import com.example.courtmate.model.ChatMessage;
import com.example.courtmate.ui.base.BaseActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ChatRoomActivity extends BaseActivity {

    public static final String EXTRA_GROUP_ID = "group_id";
    public static final String EXTRA_GROUP_NAME = "group_name";

    private static final String TAG = "ChatRoomActivity";

    private FirebaseFirestore db;
    private FirebaseUser currentUser;
    private String groupId;
    private ListenerRegistration messagesListener;

    private ChatMessageAdapter adapter;
    private RecyclerView rvMessages;
    private EditText etMessage;
    private ImageButton btnSend;
    private boolean isSendingMessage;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat_room);

        View headerChat = findViewById(R.id.headerChat);
        if (headerChat != null) {
            final int baseTop = headerChat.getPaddingTop();
            final int baseTopMargin =
                    ((ViewGroup.MarginLayoutParams) headerChat.getLayoutParams()).topMargin;
            ViewCompat.setOnApplyWindowInsetsListener(headerChat, (v, insets) -> {
                Insets bars = insets.getInsets(WindowInsetsCompat.Type.statusBars());
                v.setPadding(v.getPaddingLeft(), baseTop, v.getPaddingRight(), v.getPaddingBottom());
                ViewGroup.MarginLayoutParams params =
                        (ViewGroup.MarginLayoutParams) v.getLayoutParams();
                params.topMargin = baseTopMargin + bars.top;
                v.setLayoutParams(params);
                return insets;
            });
        }

        View bottomInputChat = findViewById(R.id.bottomInputChat);
        if (bottomInputChat != null) {
            final int baseBottom = bottomInputChat.getPaddingBottom();
            final int baseBottomMargin =
                    ((ViewGroup.MarginLayoutParams) bottomInputChat.getLayoutParams()).bottomMargin;
            ViewCompat.setOnApplyWindowInsetsListener(bottomInputChat, (v, insets) -> {
                Insets bars = insets.getInsets(WindowInsetsCompat.Type.navigationBars() | WindowInsetsCompat.Type.ime());
                v.setPadding(v.getPaddingLeft(), v.getPaddingTop(), v.getPaddingRight(), baseBottom);
                ViewGroup.MarginLayoutParams params =
                        (ViewGroup.MarginLayoutParams) v.getLayoutParams();
                params.bottomMargin = baseBottomMargin + bars.bottom;
                v.setLayoutParams(params);
                return insets;
            });
        }

        groupId = getIntent().getStringExtra(EXTRA_GROUP_ID);
        String groupName = getIntent().getStringExtra(EXTRA_GROUP_NAME);
        if (groupId == null || groupId.isEmpty()) {
            finish();
            return;
        }

        currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) {
            Toast.makeText(this, R.string.chat_login_required, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        db = FirebaseFirestore.getInstance();

        ImageButton btnBack = findViewById(R.id.btnBack);
        TextView tvRoomTitle = findViewById(R.id.tvRoomTitle);
        TextView tvGroupAvatar = findViewById(R.id.tvGroupAvatar);
        rvMessages = findViewById(R.id.rvMessages);
        etMessage = findViewById(R.id.etMessage);
        btnSend = findViewById(R.id.btnSend);

        tvRoomTitle.setText(groupName != null ? groupName : "");
        tvGroupAvatar.setText(getGroupInitials(groupName));
        btnBack.setOnClickListener(v -> finish());
        btnSend.setOnClickListener(v -> sendMessage());

        adapter = new ChatMessageAdapter(currentUser.getUid());
        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        layoutManager.setStackFromEnd(true);
        rvMessages.setLayoutManager(layoutManager);
        rvMessages.setAdapter(adapter);

        listenForMessages();
    }

    private CollectionReference messagesRef() {
        return db.collection("chat_groups").document(groupId).collection("messages");
    }

    private void listenForMessages() {
        messagesListener = messagesRef()
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) {
                        Log.e(TAG, "Listen failed", error);
                        Toast.makeText(ChatRoomActivity.this, String.valueOf(error.getMessage()), Toast.LENGTH_LONG).show();
                        return;
                    }
                    if (snapshot == null) {
                        return;
                    }
                    List<ChatMessage> messages = snapshot.toObjects(ChatMessage.class);
                    adapter.submitList(messages);
                    if (!messages.isEmpty()) {
                        rvMessages.scrollToPosition(messages.size() - 1);
                    }
                });
    }

    private void sendMessage() {
        if (isSendingMessage) {
            return;
        }

        String text = etMessage.getText().toString().trim();
        if (text.isEmpty()) {
            return;
        }

        isSendingMessage = true;
        btnSend.setEnabled(false);
        Map<String, Object> data = new HashMap<>();
        data.put("senderId", currentUser.getUid());
        data.put("senderName", getDisplayName());
        data.put("text", text);
        data.put("createdAt", System.currentTimeMillis());

        messagesRef().add(data)
                .addOnSuccessListener(ref -> {
                    isSendingMessage = false;
                    btnSend.setEnabled(true);
                    if (etMessage.getText().toString().trim().equals(text)) {
                        etMessage.setText("");
                    }
                })
                .addOnFailureListener(e -> {
                    isSendingMessage = false;
                    btnSend.setEnabled(true);
                    Log.e(TAG, "Send failed", e);
                    Toast.makeText(this, R.string.chat_send_failed, Toast.LENGTH_SHORT).show();
                });
    }

    private String getDisplayName() {
        String name = currentUser.getDisplayName();
        if (name != null && !name.isEmpty()) {
            return name;
        }
        String email = currentUser.getEmail();
        return email != null ? email : "";
    }

    private String getGroupInitials(String groupName) {
        if (groupName == null || groupName.trim().isEmpty()) {
            return "CM";
        }

        String[] words = groupName.trim().split("\\s+");
        if (words.length == 1) {
            return words[0].substring(0, 1).toUpperCase(Locale.getDefault());
        }
        return (words[0].substring(0, 1) + words[words.length - 1].substring(0, 1))
                .toUpperCase(Locale.getDefault());
    }

    @Override
    protected void onDestroy() {
        if (messagesListener != null) {
            messagesListener.remove();
        }
        super.onDestroy();
    }
}