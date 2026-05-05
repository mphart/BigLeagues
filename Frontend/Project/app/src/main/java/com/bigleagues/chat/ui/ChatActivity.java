package com.bigleagues.chat.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.Nullable;
import com.bigleagues.base.BaseAuthenticatedActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bigleagues.R;
import com.bigleagues.chat.ChatManager;
import com.bigleagues.chat.ChatSocketKey;
import com.bigleagues.chat.WebSocketService;
import com.bigleagues.chat.model.Message;
import com.bigleagues.data.ApiEndpoints;
import com.bigleagues.data.SessionManager;

import java.util.Locale;

/**
 * Activity for displaying and interacting with a chat room.
 * It manages the WebSocket connection for a specific chat room, displays messages in a RecyclerView,
 * and allows users to send new messages.
 */
public class ChatActivity extends BaseAuthenticatedActivity {

    /** Intent extra key for the type of chat (e.g., "league", "team"). */
    public static final String EXTRA_CHAT_TYPE = "chatType";
    /** Intent extra key for the room ID. */
    public static final String EXTRA_ROOM_ID = "roomId";
    /** Intent extra key for the display name of the chat. */
    public static final String EXTRA_CHAT_NAME = "chatName";

    private String chatType;
    private long roomId;
    private String chatName;
    private String socketKey;
    private String accessToken;
    private String currentUsername;

    private RecyclerView recyclerView;
    private MessageAdapter adapter;
    private EditText messageInput;
    private ImageButton sendButton;
    private ImageButton backButton;
    private TextView tvChatName;
    private TextView tvChatSubtitle;
    private boolean isConnected = false;

    /**
     * Listener that receives new messages from ChatManager and updates the UI.
     */
    private final ChatManager.MessageListener messageListener = new ChatManager.MessageListener() {
        @Override
        public void onNewMessage(Message message) {
            if (message == null) {
                return;
            }

            if (chatType == null) {
                return;
            }

            // Verify the message belongs to this chat room
            if (!chatType.equalsIgnoreCase(message.getChatType()) || roomId != message.getRoomId()) {
                return;
            }

            runOnUiThread(() -> {
                adapter.addMessage(message);
                recyclerView.scrollToPosition(adapter.getItemCount() - 1);
            });
        }
    };

    private final ChatManager.ConnectionListener connectionListener = new ChatManager.ConnectionListener() {
        @Override
        public void onConnectionStatus(String key, boolean connected, String message) {
            if (socketKey == null || key == null || !socketKey.equals(key)) {
                return;
            }

            runOnUiThread(() -> updateConnectionState(connected, message));
        }
    };

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);

        // Get intent extras
        chatType = normalizeChatType(getIntent().getStringExtra(EXTRA_CHAT_TYPE));
        roomId = getIntent().getLongExtra(EXTRA_ROOM_ID, -1L);
        chatName = getIntent().getStringExtra(EXTRA_CHAT_NAME);

        SessionManager sessionManager = new SessionManager(this);
        accessToken = sessionManager.getAccessToken();
        currentUsername = sessionManager.getUsername();

        // Set defaults if extras are missing
        if (chatType == null || chatType.trim().isEmpty()) {
            chatType = "team";
        }

        if (chatName == null || chatName.trim().isEmpty()) {
            chatName = buildDefaultChatName(chatType, roomId);
        }

        socketKey = ChatSocketKey.forRoom(chatType, roomId);

        // Initialize UI components
        recyclerView = findViewById(R.id.recyclerMessages);
        messageInput = findViewById(R.id.etMessage);
        sendButton = findViewById(R.id.btnSend);
        backButton = findViewById(R.id.btnBack);
        tvChatName = findViewById(R.id.tvChatName);
        tvChatSubtitle = findViewById(R.id.tvChatSubtitle);

        tvChatName.setText(chatName);
        tvChatSubtitle.setText("Connecting...");

        // Setup RecyclerView
        adapter = new MessageAdapter();
        adapter.setCurrentUsername(currentUsername);
        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        layoutManager.setStackFromEnd(true);
        recyclerView.setLayoutManager(layoutManager);
        recyclerView.setAdapter(adapter);

        backButton.setOnClickListener(v -> finish());
        sendButton.setOnClickListener(v -> sendCurrentMessage());
        updateConnectionState(false, "Connecting...");

    }

    @Override
    protected void onStart() {
        super.onStart();
        ChatManager.getInstance().addListener(messageListener);
        ChatManager.getInstance().addConnectionListener(connectionListener);
        connectToChat();
    }

    @Override
    protected void onStop() {
        super.onStop();
        ChatManager.getInstance().removeListener(messageListener);
        ChatManager.getInstance().removeConnectionListener(connectionListener);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        // Disconnect from WebSocket when activity is destroyed
        Intent serviceIntent = new Intent(this, WebSocketService.class);
        serviceIntent.setAction(WebSocketService.ACTION_DISCONNECT);
        serviceIntent.putExtra(WebSocketService.EXTRA_KEY, socketKey);
        startService(serviceIntent);
    }

    /**
     * Reads the message from input field and sends plain text over WebSocket.
     */
    private void sendCurrentMessage() {
        String text = messageInput.getText().toString().trim();
        if (text.isEmpty()) {
            return;
        }

        if (!isConnected) {
            tvChatSubtitle.setText("Can't connect to chat");
            return;
        }

        Intent sendIntent = new Intent(this, WebSocketService.class);
        sendIntent.setAction(WebSocketService.ACTION_SEND_MESSAGE);
        sendIntent.putExtra(WebSocketService.EXTRA_KEY, socketKey);
        sendIntent.putExtra(WebSocketService.EXTRA_MESSAGE, text);
        startService(sendIntent);

        messageInput.setText("");
    }

    /**
     * Constructs the WebSocket URL for the specific chat room.
     * @param normalizedChatType chat type normalized to "league" or "team"
     * @param roomId room ID
     * @return backend endpoint URL
     */
    private String buildSocketUrl(String normalizedChatType, long roomId) {
        return ApiEndpoints.WS_URL + "/chat/" + normalizedChatType + "/" + roomId;
    }

    private void connectToChat() {
        Intent serviceIntent = new Intent(this, WebSocketService.class);
        serviceIntent.setAction(WebSocketService.ACTION_CONNECT);
        serviceIntent.putExtra(WebSocketService.EXTRA_KEY, socketKey);
        serviceIntent.putExtra(WebSocketService.EXTRA_URL, buildSocketUrl(chatType, roomId));
        serviceIntent.putExtra(WebSocketService.EXTRA_CHAT_TYPE, chatType);
        serviceIntent.putExtra(WebSocketService.EXTRA_ROOM_ID, roomId);
        serviceIntent.putExtra(WebSocketService.EXTRA_AUTH_TOKEN, accessToken);
        startService(serviceIntent);
    }

    private String normalizeChatType(String rawType) {
        if (rawType == null) {
            return "team";
        }

        String lower = rawType.trim().toLowerCase(Locale.US);
        if ("league".equals(lower)) {
            return "league";
        }
        return "team";
    }

    /**
     * Builds a default display name for the chat room based on its type and ID.
     * @param chatType The type of chat.
     * @param roomId The room ID.
     * @return A formatted chat name.
     */
    private String buildDefaultChatName(String chatType, long roomId) {
        String prettyType;

        if ("league".equalsIgnoreCase(chatType)) {
            prettyType = "League Chat";
        } else if ("team".equalsIgnoreCase(chatType)) {
            prettyType = "Team Chat";
        } else if ("direct".equalsIgnoreCase(chatType)) {
            prettyType = "Direct Message";
        } else {
            prettyType = "Chat";
        }

        if (roomId >= 0) {
            return prettyType + " #" + roomId;
        }

        return prettyType;
    }

    /**
     * Formats a subtitle string for the chat header.
     * @param chatType The type of chat.
     * @param roomId The room ID.
     * @return A formatted subtitle string.
     */
    private String formatSubtitle(String chatType, long roomId) {
        String typeLabel;

        if ("league".equalsIgnoreCase(chatType)) {
            typeLabel = "League";
        } else if ("team".equalsIgnoreCase(chatType)) {
            typeLabel = "Team";
        } else if ("direct".equalsIgnoreCase(chatType)) {
            typeLabel = "Direct Message";
        } else {
            typeLabel = "Messaging";
        }

        if (roomId >= 0) {
            return typeLabel + " - Room " + roomId;
        }

        return typeLabel;
    }

    private void updateConnectionState(boolean connected, String message) {
        isConnected = connected;
        sendButton.setEnabled(connected);
        messageInput.setEnabled(connected);

        if (connected) {
            tvChatSubtitle.setText(formatSubtitle(chatType, roomId) + " - Connected");
            return;
        }

        if (message == null || message.trim().isEmpty()) {
            tvChatSubtitle.setText("Can't connect to chat");
        } else {
            tvChatSubtitle.setText(message);
        }
    }
}

