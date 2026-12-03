package com.example.courtmate.model;

import java.util.ArrayList;
import java.util.List;

public class AiChatMessage {
    public static final String SENDER_USER = "USER";
    public static final String SENDER_BOT = "BOT";
    public static final String SENDER_TYPING = "TYPING";

    private final String id;
    private final String senderType;
    private final String text;
    private final long timestamp;
    private final List<String> quickPrompts;

    public AiChatMessage(String id, String senderType, String text, long timestamp, List<String> quickPrompts) {
        this.id = id;
        this.senderType = senderType;
        this.text = text;
        this.timestamp = timestamp;
        this.quickPrompts = quickPrompts != null ? quickPrompts : new ArrayList<>();
    }

    public AiChatMessage(String senderType, String text) {
        this(String.valueOf(System.currentTimeMillis()), senderType, text, System.currentTimeMillis(), new ArrayList<>());
    }

    public String getId() {
        return id;
    }

    public String getSenderType() {
        return senderType;
    }

    public String getText() {
        return text;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public List<String> getQuickPrompts() {
        return quickPrompts;
    }

    public boolean isUser() {
        return SENDER_USER.equalsIgnoreCase(senderType);
    }

    public boolean isTyping() {
        return SENDER_TYPING.equalsIgnoreCase(senderType);
    }
}
