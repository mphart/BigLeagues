package com.bigleagues.ai;

import android.content.Context;
import android.util.Log;

import com.bigleagues.data.ApiEndpoints;
import com.bigleagues.data.SessionManager;

import org.json.JSONObject;

import java.io.IOException;
import java.net.SocketTimeoutException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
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
            StringBuilder fullResponse = new StringBuilder();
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
                Request request = requestBuilder.build();

                try (Response response = client.newCall(request).execute()) {
                    if (!response.isSuccessful() || response.body() == null) {
                        String errorBody = response.body() != null ? response.body().string() : "";
                        String bodyPreview = errorBody.length() > 200 ? errorBody.substring(0, 200) : errorBody;
                        Log.e(TAG, "AI stream failed: code=" + response.code()
                                + " url=" + ApiEndpoints.AI_STREAM_URL
                                + " body=" + bodyPreview);
                        if (response.code() == 404) {
                            listener.onError("Sorry, there is a problem right now.");
                        } else {
                            listener.onError("AI request failed (HTTP " + response.code() + ")");
                        }
                        return;
                    }

                    BufferedSource source = response.body().source();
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
                            String data = line.substring(5).trim();

                            if ("token".equals(currentEvent)) {
                                fullResponse.append(data);
                                listener.onToken(data);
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
            } catch (Exception e) {
                Log.e(TAG, "AI stream exception", e);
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
            Request request = requestBuilder.build();

            try (Response response = client.newCall(request).execute()) {
                Log.d(TAG, "AI reset response code=" + response.code());
            } catch (IOException e) {
                Log.e(TAG, "AI reset failed", e);
            }
        });
    }

    private String errorMessage(Exception e) {
        String message = e.getMessage();
        if (message == null || message.trim().isEmpty()) {
            return "Unable to reach AI service";
        }
        return message;
    }
}
