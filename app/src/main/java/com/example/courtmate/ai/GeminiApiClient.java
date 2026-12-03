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
    private static final String BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models/";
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
        String apiKey = getApiKey(context);
        if (apiKey.isEmpty()) {
            mainHandler.post(() -> callback.onError("NO_API_KEY"));
            return;
        }

        String url = BASE_URL + DEFAULT_GEMINI_MODEL + ":generateContent";
        String jsonPayload = buildRequestBodyJson(systemPrompt, history, userPrompt);

        RequestBody body = RequestBody.create(jsonPayload, JSON_MEDIA_TYPE);
        Request request = new Request.Builder()
                .url(url)
                .addHeader("x-goog-api-key", apiKey)
                .post(body)
                .build();

        executeWithRetry(request, 0, callback);
    }

    private void executeWithRetry(Request request, int attemptCount, ApiCallback callback) {
        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                Log.e(TAG, "Request failed (attempt " + (attemptCount + 1) + "): " + sanitizeLogMessage(e.getMessage()));
                if (attemptCount < 2) {
                    long delayMillis = (long) Math.pow(2, attemptCount) * 1000;
                    mainHandler.postDelayed(() -> executeWithRetry(request, attemptCount + 1, callback), delayMillis);
                } else {
                    mainHandler.post(() -> callback.onError("NETWORK_ERROR"));
                }
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                int code = response.code();
                ResponseBody responseBody = response.body();
                String bodyString = responseBody != null ? responseBody.string() : "";

                if (code == 200) {
                    String extractedText = parseResponseJson(bodyString);
                    if (extractedText != null && !extractedText.trim().isEmpty()) {
                        mainHandler.post(() -> callback.onSuccess(extractedText.trim()));
                    } else {
                        mainHandler.post(() -> callback.onError("EMPTY_RESPONSE"));
                    }
                } else if ((code == 429 || code == 500 || code == 503) && attemptCount < 2) {
                    Log.w(TAG, "HTTP " + code + " error (attempt " + (attemptCount + 1) + "). Retrying...");
                    long delayMillis = (long) Math.pow(2, attemptCount) * 1000;
                    mainHandler.postDelayed(() -> executeWithRetry(request, attemptCount + 1, callback), delayMillis);
                } else {
                    Log.e(TAG, "HTTP " + code + " error: " + sanitizeLogMessage(bodyString));
                    mainHandler.post(() -> callback.onError("HTTP_" + code));
                }
            }
        });
    }

    private String buildRequestBodyJson(String systemPrompt, List<AiChatMessage> history, String userPrompt) {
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

        if (history != null) {
            for (AiChatMessage msg : history) {
                if (msg.isTyping()) continue;
                JsonObject contentObj = new JsonObject();
                contentObj.addProperty("role", msg.isUser() ? "user" : "model");
                JsonArray partsArray = new JsonArray();
                JsonObject textObj = new JsonObject();
                textObj.addProperty("text", msg.getText() != null ? msg.getText() : "");
                partsArray.add(textObj);
                contentObj.add("parts", partsArray);
                contents.add(contentObj);
            }
        }

        JsonObject userContentObj = new JsonObject();
        userContentObj.addProperty("role", "user");
        JsonArray userPartsArray = new JsonArray();
        JsonObject userTextObj = new JsonObject();
        userTextObj.addProperty("text", userPrompt != null ? userPrompt : "");
        userPartsArray.add(userTextObj);
        userContentObj.add("parts", userPartsArray);
        contents.add(userContentObj);

        root.add("contents", contents);

        return gson.toJson(root);
    }

    private String parseResponseJson(String jsonResponse) {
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

    private String sanitizeLogMessage(String message) {
        if (message == null) return "";
        return message.replaceAll("key=[A-Za-z0-9_-]+", "key=***REDACTED***");
    }
}
