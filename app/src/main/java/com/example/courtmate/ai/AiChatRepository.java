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

            String systemPrompt =
                    "Bạn là CourtMate AI, trợ lý thông minh trong ứng dụng đặt sân thể thao CourtMate.\n\n" +

                            "CÁCH TRẢ LỜI:\n" +
                            "- Chỉ trả lời về thể thao và app CourtMate, chủ đề khác thì từ chối lịch sự.\n" +
                            "- Trò chuyện tự nhiên, thân thiện, lịch sự bằng tiếng Việt (hoặc ngôn ngữ người dùng hỏi).\n" +
                            "- Ngắn gọn, tối đa 5 câu hoặc 5 bước.\n" +
                            "- Nhớ ngữ cảnh các lượt hội thoại trước.\n" +
                            "- Được trả lời lời chào, kiến thức thông thường và thể thao (Pickleball, cầu lông, Tennis, bóng đá...).\n" +
                            "- Về app, sân, giá, địa chỉ, lịch trống: chỉ dùng thông tin bên dưới, không tự bịa. Không có thì nói là chưa có thông tin.\n" +
                            "- Nếu câu hỏi chưa đủ rõ, hãy hỏi lại người dùng.\n" +
                            "- Bạn không tự đặt hay hủy sân được, chỉ hướng dẫn người dùng thao tác.\n\n" +

                            "THÔNG TIN VỀ APP:\n" +
                            "- Các tab chính: Trang chủ, Buổi chơi, Tin nhắn, Cá nhân.\n" +
                            "- Đặt sân: tab Buổi chơi > Câu lạc bộ > chọn một câu lạc bộ > Đặt sân > chọn ngày, sân, giờ > kiểm tra thông tin > xác nhận.\n" +
                            "- Thanh toán: trả tại sân bằng tiền mặt hoặc chuyển khoản. App không thu tiền.\n" +
                            "- Khi đến sân: đến trước 10 phút và đưa mã đặt sân cho lễ tân.\n" +
                            "- Xem hoặc hủy lịch: tab Cá nhân > Lịch đặt của tôi > chọn lịch > Hủy đặt sân.\n" +
                            "- Tham gia kèo: tab Buổi chơi > Kèo > chọn kèo > Tham gia kèo.\n" +
                            "- Đổi ngôn ngữ, xem thông báo, gửi góp ý: trong tab Cá nhân.\n\n" +

                            "DỮ LIỆU THỰC TẾ TỪ DATABASE:\n" + queryResult.contextSummary;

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
