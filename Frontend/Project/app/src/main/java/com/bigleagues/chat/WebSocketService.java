package com.bigleagues.chat;

import android.app.Service;
import android.content.Intent;
import android.os.IBinder;
import android.util.Log;

import androidx.annotation.Nullable;

import com.bigleagues.chat.model.ChatMessagePayload;
import com.bigleagues.chat.model.Message;
import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;

import org.java_websocket.client.WebSocketClient;
import org.java_websocket.handshake.ServerHandshake;

import java.net.URI;
import java.util.HashMap;
import java.util.Map;

/**
 * An Android Service that manages WebSocket connections for chat functionality.
 * It handles connecting to, disconnecting from, and sending messages over multiple WebSocket connections,
 * each identified by a unique key. Received messages are dispatched via {@link ChatManager}.
 */
public class WebSocketService extends Service {

    /** Action to initiate a WebSocket connection. */
    public static final String ACTION_CONNECT = "com.bigleagues.chat.CONNECT";
    /** Action to close a WebSocket connection. */
    public static final String ACTION_DISCONNECT = "com.bigleagues.chat.DISCONNECT";
    /** Action to send a message over an existing WebSocket connection. */
    public static final String ACTION_SEND_MESSAGE = "com.bigleagues.chat.SEND_MESSAGE";

    /** Intent extra key for the unique identifier of the chat session. */
    public static final String EXTRA_KEY = "key";
    /** Intent extra key for the WebSocket server URL. */
    public static final String EXTRA_URL = "url";
    /** Intent extra key for the JSON message to be sent. */
    public static final String EXTRA_MESSAGE = "message";

    private final Map<String, WebSocketClient> webSockets = new HashMap<>();
    private final Gson gson = new Gson();

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null || intent.getAction() == null) {
            return START_STICKY;
        }

        String action = intent.getAction();

        if (ACTION_CONNECT.equals(action)) {
            String key = intent.getStringExtra(EXTRA_KEY);
            String url = intent.getStringExtra(EXTRA_URL);
            connectWebSocket(key, url);

        } else if (ACTION_DISCONNECT.equals(action)) {
            String key = intent.getStringExtra(EXTRA_KEY);
            disconnectWebSocket(key);

        } else if (ACTION_SEND_MESSAGE.equals(action)) {
            String key = intent.getStringExtra(EXTRA_KEY);
            String messageJson = intent.getStringExtra(EXTRA_MESSAGE);
            sendMessage(key, messageJson);
        }

        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();

        for (WebSocketClient client : webSockets.values()) {
            if (client != null) {
                client.close();
            }
        }
        webSockets.clear();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    /**
     * Establishes a WebSocket connection for the given key and URL.
     * @param key Unique identifier for this connection.
     * @param url WebSocket server URL.
     */
    private void connectWebSocket(String key, String url) {
        if (key == null || url == null) {
            Log.e("WebSocketService", "Missing key or url");
            return;
        }

        WebSocketClient existing = webSockets.get(key);
        if (existing != null && existing.isOpen()) {
            Log.d("WebSocketService", "Socket already connected for " + key);
            return;
        }

        try {
            URI serverUri = URI.create(url);

            WebSocketClient client = new WebSocketClient(serverUri) {
                @Override
                public void onOpen(ServerHandshake handshakedata) {
                    Log.d("WebSocketService", "Connected: " + key);
                }

                @Override
                public void onMessage(String rawMessage) {
                    try {
                        ChatMessagePayload payload =
                                gson.fromJson(rawMessage, ChatMessagePayload.class);

                        Message message = payload.toMessage();
                        ChatManager.getInstance().dispatchMessage(message);

                    } catch (JsonSyntaxException e) {
                        Log.e("WebSocketService", "Failed to parse incoming JSON: " + rawMessage, e);
                    } catch (Exception e) {
                        Log.e("WebSocketService", "Error handling incoming message", e);
                    }
                }

                @Override
                public void onClose(int code, String reason, boolean remote) {
                    Log.d("WebSocketService", "Closed: " + key + " reason=" + reason);
                    webSockets.remove(key);
                }

                @Override
                public void onError(Exception ex) {
                    Log.e("WebSocketService", "Error for " + key, ex);
                }
            };

            webSockets.put(key, client);
            client.connect();

        } catch (Exception e) {
            Log.e("WebSocketService", "connectWebSocket failed", e);
        }
    }

    /**
     * Disconnects and removes the WebSocket connection associated with the given key.
     * @param key The key of the connection to close.
     */
    private void disconnectWebSocket(String key) {
        WebSocketClient client = webSockets.get(key);
        if (client != null) {
            client.close();
            webSockets.remove(key);
        }
    }

    /**
     * Sends a message over the WebSocket connection associated with the given key.
     * @param key The key of the connection to use.
     * @param messageJson The JSON string representation of the message.
     */
    private void sendMessage(String key, String messageJson) {
        if (key == null || messageJson == null) {
            Log.e("WebSocketService", "Missing key or messageJson");
            return;
        }

        WebSocketClient socket = webSockets.get(key);
        if (socket != null && socket.isOpen()) {
            socket.send(messageJson);
        } else {
            Log.w("WebSocketService", "Socket not open for key=" + key);
        }
    }
}