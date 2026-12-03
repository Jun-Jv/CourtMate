package com.example.courtmate.ai;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.example.courtmate.BuildConfig;
import com.example.courtmate.model.AiChatMessage;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;

public class GeminiApiClient {

    private static final String TAG = "GeminiApiClient";

    public static final String DEFAULT_GEMINI_MODEL = "gemini-3.1-flash-lite";
    private static final String[] GEMINI_MODELS = {
            DEFAULT_GEMINI_MODEL,
            "gemini-3.5-flash-lite",
            "gemini-3.8-flash"
    };
    private static final String GEMINI_BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models/";

    private static final String GROQ_URL = "https://api.groq.com/openai/v1/chat/completions";
    private static final String GROQ_MODEL = "openai/gpt-oss-120b";

    private static final String FREEMODEL_URL = "https://cc.freemodel.dev/v1/messages";
    private static final String FREEMODEL_MODEL = "claude-sonnet-4-6";

    private static final MediaType JSON_MEDIA_TYPE = MediaType.parse("application/json; charset=utf-8");
    private static final String PREF_NAME = "courtmate_ai_prefs";
    private static final String KEY_CUSTOM_API_KEY = "custom_gemini_api_key";

    private final OkHttpClient client;
    private final Gson gson;
    private final Handler mainHandler;

    public interface ApiCallback {
        void onSuccess(String responseText);

        void onError(String errorMessage);
    }

    private static class RoleMessage {
        final String role;
        String text;

        RoleMessage(String role, String text) {
            this.role = role;
            this.text = text;
        }
    }

    public GeminiApiClient() {
        this.client = new OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .writeTimeout(15, TimeUnit.SECONDS)
                .build();
        this.gson = new Gson();
        this.mainHandler = new Handler(Looper.getMainLooper());
    }

    public static String getApiKey(Context context) {
        if (context != null) {
            SharedPreferences prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
            String customKey = prefs.getString(KEY_CUSTOM_API_KEY, null);
            if (customKey != null && !customKey.trim().isEmpty()) {
                return customKey.trim();
            }
        }
        return BuildConfig.GEMINI_API_KEY;
    }

    public static void saveApiKey(Context context, String apiKey) {
        if (context != null) {
            SharedPreferences prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
            prefs.edit().putString(KEY_CUSTOM_API_KEY, apiKey != null ? apiKey.trim() : "").apply();
        }
    }

    public void generateResponse(Context context, String systemPrompt, List<AiChatMessage> history, String userPrompt, ApiCallback callback) {
        String geminiKey = getApiKey(context);
        String groqKey = BuildConfig.GROQ_API_KEY != null ? BuildConfig.GROQ_API_KEY.trim() : "";
        String freeModelKey = BuildConfig.FREEMODEL_API_KEY != null ? BuildConfig.FREEMODEL_API_KEY.trim() : "";

        if (geminiKey.isEmpty() && groqKey.isEmpty() && freeModelKey.isEmpty()) {
            mainHandler.post(() -> callback.onError("NO_API_KEY"));
            return;
        }

        tryGeminiModels(geminiKey, groqKey, freeModelKey, systemPrompt, history, userPrompt, 0, 0, callback);
    }


    private void tryGeminiModels(String geminiKey, String groqKey, String freeModelKey,
                                 String systemPrompt, List<AiChatMessage> history, String userPrompt,
                                 int modelIndex, int networkRetryCount, ApiCallback callback) {
        if (geminiKey.isEmpty() || modelIndex >= GEMINI_MODELS.length) {
            tryGroq(groqKey, freeModelKey, systemPrompt, history, userPrompt, "GEMINI_FAILED", callback);
            return;
        }

        String currentModel = GEMINI_MODELS[modelIndex];
        String url = GEMINI_BASE_URL + currentModel + ":generateContent";
        String jsonPayload = buildGeminiRequestJson(systemPrompt, history, userPrompt);

        RequestBody body = RequestBody.create(jsonPayload, JSON_MEDIA_TYPE);
        Request request = new Request.Builder()
                .url(url)
                .addHeader("x-goog-api-key", geminiKey)
                .post(body)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                Log.w(TAG, "Gemini (" + currentModel + ") network error: " + sanitizeLogMessage(e.getMessage()));
                if (networkRetryCount < 1) {
                    mainHandler.postDelayed(() -> tryGeminiModels(geminiKey, groqKey, freeModelKey,
                            systemPrompt, history, userPrompt, modelIndex, networkRetryCount + 1, callback), 1000);
                } else {
                    tryGroq(groqKey, freeModelKey, systemPrompt, history, userPrompt, "NETWORK_ERROR", callback);
                }
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                int code = response.code();
                String bodyString;
                try (ResponseBody responseBody = response.body()) {
                    bodyString = responseBody != null ? responseBody.string() : "";
                }

                if (code == 200) {
                    String extractedText = parseGeminiResponseJson(bodyString);
                    if (extractedText != null && !extractedText.trim().isEmpty()) {
                        mainHandler.post(() -> callback.onSuccess(extractedText.trim()));
                        return;
                    }
                }

                Log.w(TAG, "Gemini (" + currentModel + ") failed with HTTP " + code + ", trying next fallback...");
                tryGeminiModels(geminiKey, groqKey, freeModelKey, systemPrompt, history, userPrompt, modelIndex + 1, 0, callback);
            }
        });
    }


    private void tryGroq(String groqKey, String freeModelKey,
                         String systemPrompt, List<AiChatMessage> history, String userPrompt,
                         String previousError, ApiCallback callback) {
        if (groqKey.isEmpty()) {
            tryFreeModel(freeModelKey, systemPrompt, history, userPrompt, previousError, callback);
            return;
        }

        String jsonPayload = buildOpenAiRequestJson(GROQ_MODEL, systemPrompt, history, userPrompt);
        RequestBody body = RequestBody.create(jsonPayload, JSON_MEDIA_TYPE);
        Request request = new Request.Builder()
                .url(GROQ_URL)
                .addHeader("Authorization", "Bearer " + groqKey)
                .post(body)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                Log.w(TAG, "Groq failed: " + sanitizeLogMessage(e.getMessage()));
                tryFreeModel(freeModelKey, systemPrompt, history, userPrompt, "GROQ_NETWORK_ERROR", callback);
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                int code = response.code();
                String bodyString;
                try (ResponseBody responseBody = response.body()) {
                    bodyString = responseBody != null ? responseBody.string() : "";
                }

                if (code == 200) {
                    String extractedText = parseOpenAiResponseJson(bodyString);
                    if (extractedText != null && !extractedText.trim().isEmpty()) {
                        Log.i(TAG, "Fallback succeeded via Groq (" + GROQ_MODEL + ")");
                        mainHandler.post(() -> callback.onSuccess(extractedText.trim()));
                        return;
                    }
                }

                Log.w(TAG, "Groq returned HTTP " + code + ": " + sanitizeLogMessage(bodyString));
                tryFreeModel(freeModelKey, systemPrompt, history, userPrompt, "GROQ_HTTP_" + code, callback);
            }
        });
    }


    private void tryFreeModel(String freeModelKey,
                              String systemPrompt, List<AiChatMessage> history, String userPrompt,
                              String previousError, ApiCallback callback) {
        if (freeModelKey.isEmpty()) {
            mainHandler.post(() -> callback.onError(previousError));
            return;
        }

        String jsonPayload = buildAnthropicRequestJson(FREEMODEL_MODEL, systemPrompt, history, userPrompt);
        RequestBody body = RequestBody.create(jsonPayload, JSON_MEDIA_TYPE);
        Request request = new Request.Builder()
                .url(FREEMODEL_URL)
                .addHeader("x-api-key", freeModelKey)
                .addHeader("anthropic-version", "2023-06-01")
                .post(body)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                Log.e(TAG, "FreeModel failed: " + sanitizeLogMessage(e.getMessage()));
                mainHandler.post(() -> callback.onError("ALL_PROVIDERS_FAILED"));
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                int code = response.code();
                String bodyString;
                try (ResponseBody responseBody = response.body()) {
                    bodyString = responseBody != null ? responseBody.string() : "";
                }

                if (code == 200) {
                    String extractedText = parseAnthropicResponseJson(bodyString);
                    if (extractedText != null && !extractedText.trim().isEmpty()) {
                        Log.i(TAG, "Fallback succeeded via FreeModel (" + FREEMODEL_MODEL + ")");
                        mainHandler.post(() -> callback.onSuccess(extractedText.trim()));
                        return;
                    }
                }

                Log.e(TAG, "FreeModel returned HTTP " + code + ": " + sanitizeLogMessage(bodyString));
                mainHandler.post(() -> callback.onError("FREEMODEL_HTTP_" + code));
            }
        });
    }


    private List<RoleMessage> buildNormalizedMessages(List<AiChatMessage> history, String userPrompt, boolean mustStartWithUser) {
        List<RoleMessage> merged = new ArrayList<>();

        if (history != null) {
            for (AiChatMessage msg : history) {
                if (msg == null || msg.isTyping()) continue;
                String text = msg.getText() != null ? msg.getText().trim() : "";
                if (text.isEmpty()) continue;

                String role = msg.isUser() ? "user" : "assistant";
                if (!merged.isEmpty() && merged.get(merged.size() - 1).role.equals(role)) {
                    merged.get(merged.size() - 1).text += "\n\n" + text;
                } else {
                    merged.add(new RoleMessage(role, text));
                }
            }
        }

        String safePrompt = userPrompt != null ? userPrompt.trim() : "";
        if (!safePrompt.isEmpty()) {
            if (merged.isEmpty()) {
                merged.add(new RoleMessage("user", safePrompt));
            } else {
                RoleMessage last = merged.get(merged.size() - 1);
                if (!last.role.equals("user")) {
                    merged.add(new RoleMessage("user", safePrompt));
                } else if (!last.text.endsWith(safePrompt)) {
                    last.text += "\n\n" + safePrompt;
                }
            }
        }

        if (mustStartWithUser) {
            while (!merged.isEmpty() && !"user".equals(merged.get(0).role)) {
                merged.remove(0);
            }
        }

        return merged;
    }

    private String buildGeminiRequestJson(String systemPrompt, List<AiChatMessage> history, String userPrompt) {
        JsonObject root = new JsonObject();

        if (systemPrompt != null && !systemPrompt.trim().isEmpty()) {
            JsonObject systemInstruction = new JsonObject();
            JsonArray parts = new JsonArray();
            JsonObject partText = new JsonObject();
            partText.addProperty("text", systemPrompt.trim());
            parts.add(partText);
            systemInstruction.add("parts", parts);
            root.add("systemInstruction", systemInstruction);
        }

        JsonArray contents = new JsonArray();
        List<RoleMessage> normalized = buildNormalizedMessages(history, userPrompt, false);
        for (RoleMessage item : normalized) {
            JsonObject contentObj = new JsonObject();
            contentObj.addProperty("role", "user".equals(item.role) ? "user" : "model");
            JsonArray partsArray = new JsonArray();
            JsonObject textObj = new JsonObject();
            textObj.addProperty("text", item.text);
            partsArray.add(textObj);
            contentObj.add("parts", partsArray);
            contents.add(contentObj);
        }

        root.add("contents", contents);
        return gson.toJson(root);
    }

    private String buildOpenAiRequestJson(String model, String systemPrompt, List<AiChatMessage> history, String userPrompt) {
        JsonObject root = new JsonObject();
        root.addProperty("model", model);

        JsonArray messages = new JsonArray();
        if (systemPrompt != null && !systemPrompt.trim().isEmpty()) {
            JsonObject sysObj = new JsonObject();
            sysObj.addProperty("role", "system");
            sysObj.addProperty("content", systemPrompt.trim());
            messages.add(sysObj);
        }

        List<RoleMessage> normalized = buildNormalizedMessages(history, userPrompt, false);
        for (RoleMessage item : normalized) {
            JsonObject msgObj = new JsonObject();
            msgObj.addProperty("role", item.role);
            msgObj.addProperty("content", item.text);
            messages.add(msgObj);
        }

        root.add("messages", messages);
        return gson.toJson(root);
    }

    private String buildAnthropicRequestJson(String model, String systemPrompt, List<AiChatMessage> history, String userPrompt) {
        JsonObject root = new JsonObject();
        root.addProperty("model", model);
        root.addProperty("max_tokens", 1024);

        if (systemPrompt != null && !systemPrompt.trim().isEmpty()) {
            root.addProperty("system", systemPrompt.trim());
        }

        JsonArray messages = new JsonArray();
        List<RoleMessage> normalized = buildNormalizedMessages(history, userPrompt, true);
        for (RoleMessage item : normalized) {
            JsonObject msgObj = new JsonObject();
            msgObj.addProperty("role", item.role);
            msgObj.addProperty("content", item.text);
            messages.add(msgObj);
        }

        root.add("messages", messages);
        return gson.toJson(root);
    }

    private String parseGeminiResponseJson(String jsonResponse) {
        try {
            JsonObject root = gson.fromJson(jsonResponse, JsonObject.class);
            if (root != null && root.has("candidates")) {
                JsonArray candidates = root.getAsJsonArray("candidates");
                if (candidates != null && candidates.size() > 0) {
                    JsonObject firstCandidate = candidates.get(0).getAsJsonObject();
                    if (firstCandidate.has("content")) {
                        JsonObject content = firstCandidate.getAsJsonObject("content");
                        if (content.has("parts")) {
                            JsonArray parts = content.getAsJsonArray("parts");
                            if (parts != null && parts.size() > 0) {
                                JsonObject firstPart = parts.get(0).getAsJsonObject();
                                if (firstPart.has("text")) {
                                    return firstPart.get("text").getAsString();
                                }
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Error parsing Gemini response: " + e.getMessage());
        }
        return null;
    }

    private String parseOpenAiResponseJson(String jsonResponse) {
        try {
            JsonObject root = gson.fromJson(jsonResponse, JsonObject.class);
            if (root != null && root.has("choices")) {
                JsonArray choices = root.getAsJsonArray("choices");
                if (choices != null && choices.size() > 0) {
                    JsonObject firstChoice = choices.get(0).getAsJsonObject();
                    if (firstChoice.has("message")) {
                        JsonObject message = firstChoice.getAsJsonObject("message");
                        if (message.has("content") && !message.get("content").isJsonNull()) {
                            return message.get("content").getAsString();
                        }
                    }
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Error parsing OpenAI/Groq response: " + e.getMessage());
        }
        return null;
    }

    private String parseAnthropicResponseJson(String jsonResponse) {
        try {
            JsonObject root = gson.fromJson(jsonResponse, JsonObject.class);
            if (root != null && root.has("content")) {
                JsonArray content = root.getAsJsonArray("content");
                if (content != null) {
                    for (int i = 0; i < content.size(); i++) {
                        JsonObject block = content.get(i).getAsJsonObject();
                        if (block.has("text") && !block.get("text").isJsonNull()) {
                            return block.get("text").getAsString();
                        }
                    }
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Error parsing Anthropic/FreeModel response: " + e.getMessage());
        }
        return null;
    }

    private String sanitizeLogMessage(String message) {
        if (message == null) return "";
        return message
                .replaceAll("key=[A-Za-z0-9_-]+", "key=***REDACTED***")
                .replaceAll("Bearer\\s+[A-Za-z0-9_.-]+", "Bearer ***REDACTED***")
                .replaceAll("fe_oa_[A-Za-z0-9_-]+", "fe_oa_***REDACTED***");
    }
}