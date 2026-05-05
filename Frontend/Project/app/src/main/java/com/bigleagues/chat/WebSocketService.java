package com.bigleagues.chat;

import android.app.Service;
import android.content.Intent;
import android.os.IBinder;
import android.util.Log;

import androidx.annotation.Nullable;

import com.bigleagues.chat.model.Message;

import org.java_websocket.client.WebSocketClient;
import org.java_websocket.handshake.ServerHandshake;

import java.net.URI;
import java.util.HashMap;
import java.util.Locale;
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
    /** Intent extra key for the plain text message to be sent. */
    public static final String EXTRA_MESSAGE = "message";
    /** Intent extra key for chat type context. */
    public static final String EXTRA_CHAT_TYPE = "chatType";
    /** Intent extra key for room ID context. */
    public static final String EXTRA_ROOM_ID = "roomId";
    /** Intent extra key for bearer token (without Bearer prefix). */
    public static final String EXTRA_AUTH_TOKEN = "authToken";

    private final Map<String, ConnectionContext> sockets = new HashMap<>();

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null || intent.getAction() == null) {
            return START_STICKY;
        }

        String action = intent.getAction();

        if (ACTION_CONNECT.equals(action)) {
            String key = intent.getStringExtra(EXTRA_KEY);
            String url = intent.getStringExtra(EXTRA_URL);
            String chatType = intent.getStringExtra(EXTRA_CHAT_TYPE);
            long roomId = intent.getLongExtra(EXTRA_ROOM_ID, -1L);
            String token = intent.getStringExtra(EXTRA_AUTH_TOKEN);
            connectWebSocket(key, url, chatType, roomId, token);

        } else if (ACTION_DISCONNECT.equals(action)) {
            String key = intent.getStringExtra(EXTRA_KEY);
            disconnectWebSocket(key);

        } else if (ACTION_SEND_MESSAGE.equals(action)) {
            String key = intent.getStringExtra(EXTRA_KEY);
            String message = intent.getStringExtra(EXTRA_MESSAGE);
            sendMessage(key, message);
        }

        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();

        for (ConnectionContext context : sockets.values()) {
            if (context != null && context.client != null) {
                context.client.close();
            }
        }
        sockets.clear();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    /**
     * Establishes a WebSocket connection for the given key and URL.
     */
    private void connectWebSocket(String key, String url, String chatType, long roomId, String token) {
        if (key == null || url == null || chatType == null || roomId < 0) {
            Log.e("WebSocketService", "Missing required connect fields");
            ChatManager.getInstance().dispatchConnectionStatus(key, false, "Can't connect to chat");
            return;
        }

        ConnectionContext existing = sockets.get(key);
        if (existing != null && existing.client != null && existing.client.isOpen()) {
            Log.d("WebSocketService", "Socket already connected for " + key);
            ChatManager.getInstance().dispatchConnectionStatus(key, true, "Connected");
            return;
        }

        try {
            URI serverUri = URI.create(url);
            String normalizedType = chatType.toUpperCase(Locale.US);

            Map<String, String> headers = new HashMap<>();
            if (token != null && !token.trim().isEmpty()) {
                headers.put("Authorization", "Bearer " + token.trim());
            }

            WebSocketClient client = new WebSocketClient(serverUri, headers) {
                @Override
                public void onOpen(ServerHandshake handshakedata) {
                    Log.d("WebSocketService", "Connected: " + key);
                    ChatManager.getInstance().dispatchConnectionStatus(key, true, "Connected");
                }

                @Override
                public void onMessage(String rawMessage) {
                    try {
                        dispatchServerPayload(rawMessage, normalizedType, roomId);
                    } catch (Exception e) {
                        Log.e("WebSocketService", "Error handling incoming message", e);
                    }
                }

                @Override
                public void onClose(int code, String reason, boolean remote) {
                    Log.d("WebSocketService", "Closed: " + key + " reason=" + reason);
                    sockets.remove(key);
                    ChatManager.getInstance().dispatchConnectionStatus(key, false, closeMessage(reason));
                }

                @Override
                public void onError(Exception ex) {
                    Log.e("WebSocketService", "Error for " + key, ex);
                    ChatManager.getInstance().dispatchConnectionStatus(key, false, "Can't connect to chat");
                }
            };

            sockets.put(key, new ConnectionContext(client));
            client.connect();

        } catch (Exception e) {
            Log.e("WebSocketService", "connectWebSocket failed", e);
            ChatManager.getInstance().dispatchConnectionStatus(key, false, "Can't connect to chat");
        }
    }

    private void dispatchServerPayload(String rawPayload, String chatType, long roomId) {
        if (rawPayload == null || rawPayload.trim().isEmpty()) {
            return;
        }

        String[] lines = rawPayload.split("\\r?\\n");
        for (String line : lines) {
            String trimmed = line.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            Message message = parseServerLine(trimmed, chatType, roomId);
            ChatManager.getInstance().dispatchMessage(message);
        }
    }

    private Message parseServerLine(String raw, String chatType, long roomId) {
        String username = "System";
        String content = raw;

        int separator = raw.indexOf(": ");
        if (separator > 0) {
            username = raw.substring(0, separator).trim();
            content = raw.substring(separator + 2).trim();
        }

        return new Message(
                null,
                chatType,
                roomId,
                username,
                content,
                null,
                null
        );
    }

    /**
     * Disconnects and removes the WebSocket connection associated with the given key.
     */
    private void disconnectWebSocket(String key) {
        ConnectionContext context = sockets.get(key);
        if (context != null && context.client != null) {
            context.client.close();
            sockets.remove(key);
        }
    }

    /**
     * Sends a message over the WebSocket connection associated with the given key.
     */
    private void sendMessage(String key, String message) {
        if (key == null || message == null) {
            Log.e("WebSocketService", "Missing key or message");
            return;
        }

        ConnectionContext context = sockets.get(key);
        if (context != null && context.client != null && context.client.isOpen()) {
            context.client.send(message);
        } else {
            Log.w("WebSocketService", "Socket not open for key=" + key);
            ChatManager.getInstance().dispatchConnectionStatus(key, false, "Can't connect to chat");
        }
    }

    private String closeMessage(String reason) {
        if (reason != null && reason.toLowerCase(Locale.US).contains("unauthorized")) {
            return "Unauthorized or not a member";
        }
        return "Chat disconnected";
    }

    private static class ConnectionContext {
        final WebSocketClient client;

        ConnectionContext(WebSocketClient client) {
            this.client = client;
        }
    }
}
