package com.bigleagues.ai;

import android.content.Context;
import android.util.Log;

import com.bigleagues.data.ApiEndpoints;
import com.bigleagues.data.SessionManager;

import org.json.JSONObject;

import java.io.IOException;
import java.net.SocketTimeoutException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;
import okio.BufferedSource;

public class AiService {
    private static final String TAG = "AiService";
    private static final MediaType JSON = MediaType.parse("application/json; charset=utf-8");

    private final OkHttpClient client;
    private final SessionManager sessionManager;
    private final ExecutorService executor;

    public AiService(Context context) {
        this.client = new OkHttpClient.Builder()
                .connectTimeout(20, TimeUnit.SECONDS)
                .readTimeout(0, TimeUnit.MILLISECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .build();
        this.sessionManager = new SessionManager(context);
        this.executor = Executors.newSingleThreadExecutor();
    }

    public String conversationId() {
        Long userId = sessionManager.getUserId();
        if (userId != null && userId > 0) {
            return "ai-user-" + userId;
        }

        String username = sessionManager.getUsername();
        if (username != null && !username.trim().isEmpty()) {
            return "ai-user-" + username.trim().toLowerCase();
        }

        return "ai-anon";
    }

    public void streamResponse(String userMessage, AiStreamListener listener) {
        if (userMessage == null || userMessage.trim().isEmpty()) {
            listener.onError("Message cannot be empty");
            return;
        }

        executor.execute(() -> {
            try {
                String convoId = conversationId();
                String token = sessionManager.getAccessToken();
                JSONObject bodyJson = new JSONObject();
                bodyJson.put("conversationId", convoId);
                bodyJson.put("message", userMessage.trim());

                Log.d(TAG, "POST " + ApiEndpoints.AI_STREAM_URL + " conversationId=" + convoId);
                Request.Builder requestBuilder = new Request.Builder()
                        .url(ApiEndpoints.AI_STREAM_URL)
                        .post(RequestBody.create(bodyJson.toString(), JSON));
                if (token != null && !token.trim().isEmpty()) {
                    requestBuilder.header("Authorization", "Bearer " + token.trim());
                }

                try (Response response = client.newCall(requestBuilder.build()).execute()) {
                    ResponseBody responseBody = response.body();
                    if (!response.isSuccessful() || responseBody == null) {
                        handleHttpError(response, responseBody, listener);
                        return;
                    }

                    if (isJsonResponse(responseBody)) {
                        handleJsonResponse(responseBody.string(), listener, convoId);
                    } else {
                        handleSseResponse(responseBody.source(), listener, convoId);
                    }
                }
            } catch (Exception e) {
                Log.e(TAG, "AI response exception", e);
                if (e instanceof SocketTimeoutException) {
                    listener.onError("The AI took too long to respond. Please try again.");
                    return;
                }
                listener.onError(errorMessage(e));
            }
        });
    }

    public void resetConversation() {
        executor.execute(() -> {
            String convoId = conversationId();
            String resetUrl = ApiEndpoints.AI_RESET_URL + "/" + convoId;
            String token = sessionManager.getAccessToken();
            Log.d(TAG, "DELETE " + resetUrl);
            Request.Builder requestBuilder = new Request.Builder()
                    .url(resetUrl)
                    .delete();
            if (token != null && !token.trim().isEmpty()) {
                requestBuilder.header("Authorization", "Bearer " + token.trim());
            }

            try (Response response = client.newCall(requestBuilder.build()).execute()) {
                Log.d(TAG, "AI reset response code=" + response.code());
            } catch (IOException e) {
                Log.e(TAG, "AI reset failed", e);
            }
        });
    }

    private void handleHttpError(Response response, ResponseBody responseBody, AiStreamListener listener)
            throws IOException {
        String errorBody = responseBody != null ? responseBody.string() : "";
        String bodyPreview = errorBody.length() > 200 ? errorBody.substring(0, 200) : errorBody;
        Log.e(TAG, "AI request failed: code=" + response.code()
                + " url=" + ApiEndpoints.AI_STREAM_URL
                + " body=" + bodyPreview);
        if (response.code() == 404) {
            listener.onError("Sorry, there is a problem right now.");
        } else {
            listener.onError("AI request failed (HTTP " + response.code() + ")");
        }
    }

    private boolean isJsonResponse(ResponseBody responseBody) {
        return responseBody.contentType() != null
                && responseBody.contentType().toString().toLowerCase().contains("application/json");
    }

    private void handleJsonResponse(String rawBody, AiStreamListener listener, String convoId) throws Exception {
        String message = parseJsonMessage(rawBody);
        Log.d(TAG, "AI JSON completed: conversationId=" + convoId
                + " chars=" + (message == null ? 0 : message.length()));

        if (message == null || message.trim().isEmpty()) {
            listener.onError("AI response did not include a message");
            return;
        }

        listener.onToken(message);
        listener.onDone(message);
    }

    private String parseJsonMessage(String rawBody) throws Exception {
        if (rawBody == null || rawBody.trim().isEmpty()) {
            return null;
        }

        JSONObject json = new JSONObject(rawBody);
        String error = json.optString("error", null);
        if (error != null && !error.trim().isEmpty() && !"null".equalsIgnoreCase(error)) {
            throw new IllegalStateException(error);
        }

        return firstNonEmpty(
                json.optString("message", null),
                json.optString("response", null),
                json.optString("reply", null),
                json.optString("content", null),
                json.optString("text", null)
        );
    }

    private void handleSseResponse(BufferedSource source, AiStreamListener listener, String convoId)
            throws IOException {
        StringBuilder fullResponse = new StringBuilder();
        String currentEvent = "message";

        while (!source.exhausted()) {
            String line = source.readUtf8Line();
            if (line == null) {
                break;
            }

            if (line.isEmpty()) {
                continue;
            }

            if (line.startsWith("event:")) {
                currentEvent = line.substring(6).trim();
            } else if (line.startsWith("data:")) {
                String data = parseSseDataText(line);

                if ("token".equals(currentEvent)) {
                    fullResponse.append(data);
                    listener.onToken(fullResponse.toString());
                } else if ("done".equals(currentEvent)) {
                    Log.d(TAG, "AI stream completed: conversationId=" + convoId
                            + " chars=" + fullResponse.length());
                    listener.onDone(fullResponse.toString());
                    return;
                } else if ("error".equals(currentEvent)) {
                    Log.e(TAG, "AI stream emitted error event: " + data);
                    listener.onError(data.isEmpty() ? "AI unavailable" : data);
                    return;
                }
            }
        }

        Log.d(TAG, "AI stream ended without explicit done: conversationId=" + convoId
                + " chars=" + fullResponse.length());
        listener.onDone(fullResponse.toString());
    }

    private String parseSseData(String line) {
        String data = line.substring(5);
        if (data.startsWith(" ")) {
            return data.substring(1);
        }
        return data;
    }

    private String parseSseDataText(String line) {
        String data = parseSseData(line);
        try {
            JSONObject json = new JSONObject(data);
            return firstNonEmpty(
                    json.optString("text", null),
                    json.optString("message", null),
                    json.optString("content", null)
            );
        } catch (Exception ignored) {
            return data;
        }
    }

    private String firstNonEmpty(String... values) {
        for (String value : values) {
            if (value != null && !value.trim().isEmpty() && !"null".equalsIgnoreCase(value)) {
                return value;
            }
        }
        return null;
    }

    private String errorMessage(Exception e) {
        String message = e.getMessage();
        if (message == null || message.trim().isEmpty()) {
            return "Unable to reach AI service";
        }
        return message;
    }
}
