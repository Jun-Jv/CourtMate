package com.example.courtmate.model;

/**
 * Một tin nhắn trong nhóm chat.
 * Firestore cần constructor rỗng và các field public.
 */
public class ChatMessage {

    public String senderId;
    public String senderName;
    public String text;
    public long createdAt;

    public ChatMessage() {
        // Bắt buộc cho Firestore
    }
}