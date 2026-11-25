package com.example.courtmate.repository;

import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.EventListener;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.ServerTimestamp;
import com.google.firebase.firestore.SetOptions;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ChatRepository {

    private static final String COLLECTION_GROUPS = "chat_groups";
    private static final String COLLECTION_MESSAGES = "messages";

    public static class ChatRoom {
        public String chatId;
        public int bookingId;
        public int sanId;
        public List<Integer> memberIds = new ArrayList<>();
        public String lastMessage;
        @ServerTimestamp
        public Date lastMessageTime;

        public ChatRoom() {}
    }

    private final FirebaseFirestore db;

    public ChatRepository() {
        this.db = FirebaseFirestore.getInstance();
    }

    public static FirebaseFirestore getDb() {
        return FirebaseFirestore.getInstance();
    }

    public static String roomId(int bookingId) {
        return "booking_" + bookingId;
    }

    public CollectionReference getMessagesReference(String groupId) {
        return db.collection(COLLECTION_GROUPS)
                .document(groupId)
                .collection(COLLECTION_MESSAGES);
    }

    public ListenerRegistration listenForMessages(String groupId, EventListener<QuerySnapshot> listener) {
        return getMessagesReference(groupId)
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .addSnapshotListener(listener);
    }

    public Task<Void> sendMessage(String groupId, String senderId, String senderName, String text) {
        Map<String, Object> data = new HashMap<>();
        data.put("senderId", senderId);
        data.put("senderName", senderName);
        data.put("text", text);
        data.put("createdAt", System.currentTimeMillis());

        return getMessagesReference(groupId)
                .add(data)
                .continueWithTask(task -> {
                    Map<String, Object> groupUpdate = new HashMap<>();
                    groupUpdate.put("lastMessage", text);
                    groupUpdate.put("lastMessageTime", FieldValue.serverTimestamp());
                    return db.collection(COLLECTION_GROUPS).document(groupId).set(groupUpdate, SetOptions.merge());
                });
    }

    public static Task<Void> createRoom(int bookingId, int sanId, int creatorUserId) {
        ChatRoom room = new ChatRoom();
        room.chatId = roomId(bookingId);
        room.bookingId = bookingId;
        room.sanId = sanId;
        room.memberIds.add(creatorUserId);
        room.lastMessage = "";
        return getDb().collection(COLLECTION_GROUPS).document(room.chatId).set(room);
    }

    public static Task<Void> addMember(int bookingId, int userId) {
        return getDb().collection(COLLECTION_GROUPS).document(roomId(bookingId))
                .update("memberIds", FieldValue.arrayUnion(userId));
    }
}
