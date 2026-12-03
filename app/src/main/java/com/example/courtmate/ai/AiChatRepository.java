package com.example.courtmate.ai;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.Transformations;

import com.example.courtmate.db.AppDatabase;
import com.example.courtmate.model.AiChatMessage;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

public class AiChatRepository {

    private final AppDatabase db;
    private final GeminiApiClient apiClient;
    private final Handler mainHandler;
    private final Gson gson;

    public interface ConversationCallback {
        void onResult(AppDatabase.AiConversation conversation);
    }

    public interface MessageCallback {
        void onResponseReady();
        void onError(String error);
    }

    public AiChatRepository(Context context) {
        this.db = AppDatabase.getInstance(context);
        this.apiClient = new GeminiApiClient();
        this.mainHandler = new Handler(Looper.getMainLooper());
        this.gson = new Gson();
    }

    public void getOrCreateActiveConversation(Context context, ConversationCallback callback) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            AppDatabase.AiConversation conv = db.aiConversationDao().getLatestConversationSync();
            if (conv == null) {
                AppDatabase.AiConversation newConv = new AppDatabase.AiConversation("Trợ lý AI CourtMate", "Xin chào! Tôi có thể giúp gì cho bạn?");
                long id = db.aiConversationDao().insert(newConv);
                conv = db.aiConversationDao().getById((int) id);
                db.aiChatMessageDao().insert(new AppDatabase.AiChatMessage(
                        (int) id,
                        AiChatMessage.SENDER_BOT,
                        "🤖 Trợ lý AI CourtMate xin chào!\n\nTôi là trợ lý AI thông minh của bạn. Bạn muốn trò chuyện về chủ đề gì, cần tìm sân thể thao hay hỏi luật chơi?",
                        gson.toJson(getDefaultPrompts())
                ));
            }
            final AppDatabase.AiConversation result = conv;
            mainHandler.post(() -> callback.onResult(result));
        });
    }

    public LiveData<List<AiChatMessage>> observeMessages(int conversationId) {
        LiveData<List<AppDatabase.AiChatMessage>> entitiesLiveData = db.aiChatMessageDao().observeMessages(conversationId);
        return Transformations.map(entitiesLiveData, entities -> {
            List<AiChatMessage> list = new ArrayList<>();
            if (entities != null) {
                for (AppDatabase.AiChatMessage entity : entities) {
                    List<String> prompts = new ArrayList<>();
                    if (entity.quickPromptsJson != null && !entity.quickPromptsJson.trim().isEmpty()) {
                        try {
                            Type type = new TypeToken<ArrayList<String>>() {}.getType();
                            prompts = gson.fromJson(entity.quickPromptsJson, type);
                        } catch (Exception ignored) {}
                    }
                    list.add(new AiChatMessage(
                            String.valueOf(entity.messageId),
                            entity.senderType,
                            entity.text,
                            entity.timestamp,
                            prompts
                    ));
                }
            }
            return list;
        });
    }

    public void sendMessage(Context context, int conversationId, String userText, MessageCallback callback) {
        if (userText == null || userText.trim().isEmpty()) {
            if (callback != null) callback.onError("Empty message");
            return;
        }

        String safeText = userText.trim();
        long now = System.currentTimeMillis();

        AppDatabase.databaseWriteExecutor.execute(() -> {
            // 1. Lưu tin nhắn User vào Room DB
            db.aiChatMessageDao().insert(new AppDatabase.AiChatMessage(
                    conversationId,
                    AiChatMessage.SENDER_USER,
                    safeText,
                    null
            ));
            db.aiConversationDao().updateLastMessage(conversationId, safeText, now);

            // 2. Truy vấn dữ liệu thực từ Room DB nếu câu hỏi liên quan đến sân / giá / lịch
            CourtDataQueryHelper.QueryResult queryResult = CourtDataQueryHelper.queryDatabaseForUserPrompt(context, safeText);

            // 3. Lấy lịch sử hội thoại trước đó để duy trì multi-turn context
            List<AppDatabase.AiChatMessage> historyEntities = db.aiChatMessageDao().getMessagesSync(conversationId);
            List<AiChatMessage> history = new ArrayList<>();
            for (AppDatabase.AiChatMessage e : historyEntities) {
                history.add(new AiChatMessage(String.valueOf(e.messageId), e.senderType, e.text, e.timestamp, null));
            }

            // 4. Xây dựng System Instruction tổng quát kết hợp dữ liệu Room DB (nếu có)
            String systemPrompt = "Bạn là CourtMate AI, trợ lý thông minh được tích hợp trong ứng dụng đặt sân thể thao CourtMate.\n" +
                    "Nhiệm vụ của bạn:\n" +
                    "- Trò chuyện tự nhiên, thân thiện và lịch sự bằng tiếng Việt (hoặc ngôn ngữ người dùng hỏi).\n" +
                    "- Trả lời linh hoạt mọi chủ đề (lời chào, giới thiệu bản thân, kiến thức thông thường, thể thao như Pickleball, cầu lông, Tennis, bóng đá, hướng dẫn sử dụng ứng dụng).\n" +
                    "- Có khả năng duy trì ngữ cảnh qua nhiều lượt hội thoại.\n" +
                    "- Nếu người dùng hỏi về tìm sân, giá, địa chỉ hoặc lịch trống, hãy sử dụng dữ liệu thực tế từ Room DB được cung cấp bên dưới để trả lời chính xác.\n" +
                    "- Không tự bịa đặt thông tin sân, giá, địa chỉ hoặc lịch trống nếu không có trong dữ liệu.\n" +
                    "- Nếu thông tin chưa đủ, hãy hỏi ngược lại người dùng.\n\n" +
                    "DỮ LIỆU THỰC TẾ TỪ ROOM DATABASE:\n" + queryResult.contextSummary;

            // 5. Luôn gọi Gemini API làm bộ máy hội thoại chính
            apiClient.generateResponse(context, systemPrompt, history, safeText, new GeminiApiClient.ApiCallback() {
                @Override
                public void onSuccess(String responseText) {
                    AppDatabase.databaseWriteExecutor.execute(() -> {
                        long botTime = System.currentTimeMillis();
                        List<String> defaultPrompts = getDefaultPrompts();
                        db.aiChatMessageDao().insert(new AppDatabase.AiChatMessage(
                                conversationId,
                                AiChatMessage.SENDER_BOT,
                                responseText,
                                gson.toJson(defaultPrompts)
                        ));
                        db.aiConversationDao().updateLastMessage(conversationId, responseText, botTime);
                        mainHandler.post(callback::onResponseReady);
                    });
                }

                @Override
                public void onError(String errorMessage) {
                    // Fallback sang LocalKnowledgeEngine / Offline Knowledge khi API lỗi hoặc mất mạng
                    AppDatabase.databaseWriteExecutor.execute(() -> {
                        LocalKnowledgeEngine.LocalAnswer fallback = LocalKnowledgeEngine.queryOfflineKnowledge(safeText);
                        String fallbackText = fallback.text;
                        if (!queryResult.fields.isEmpty() && (safeText.toLowerCase(java.util.Locale.ROOT).contains("sân") || safeText.toLowerCase(java.util.Locale.ROOT).contains("giá"))) {
                            fallbackText = LocalKnowledgeEngine.formatCourtSearchResult(queryResult.fields, safeText);
                        }
                        long botTime = System.currentTimeMillis();
                        db.aiChatMessageDao().insert(new AppDatabase.AiChatMessage(
                                conversationId,
                                AiChatMessage.SENDER_BOT,
                                fallbackText,
                                gson.toJson(fallback.quickPrompts)
                        ));
                        db.aiConversationDao().updateLastMessage(conversationId, fallbackText, botTime);
                        mainHandler.post(callback::onResponseReady);
                    });
                }
            });
        });
    }

    private List<String> getDefaultPrompts() {
        List<String> list = new ArrayList<>();
        list.add("Tìm sân Pickleball");
        list.add("Tìm sân cầu lông");
        list.add("Luật chơi Pickleball");
        list.add("Hướng dẫn đặt sân");
        return list;
    }
}
