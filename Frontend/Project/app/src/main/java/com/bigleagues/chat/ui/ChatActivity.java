package com.bigleagues.chat.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bigleagues.R;
import com.bigleagues.chat.ChatManager;
import com.bigleagues.chat.ChatSocketKey;
import com.bigleagues.chat.WebSocketService;
import com.bigleagues.chat.model.ChatMessagePayload;
import com.bigleagues.chat.model.Message;
import com.google.gson.Gson;

/**
 * Activity for displaying and interacting with a chat room.
 * It manages the WebSocket connection for a specific chat room, displays messages in a RecyclerView,
 * and allows users to send new messages.
 */
public class ChatActivity extends AppCompatActivity {

    /** Intent extra key for the type of chat (e.g., "league", "team"). */
    public static final String EXTRA_CHAT_TYPE = "chatType";
    /** Intent extra key for the room ID. */
    public static final String EXTRA_ROOM_ID = "roomId";
    /** Intent extra key for the sender's username. */
    public static final String EXTRA_USERNAME = "username";
    /** Intent extra key for the display name of the chat. */
    public static final String EXTRA_CHAT_NAME = "chatName";

    private String chatType;
    private long roomId;
    private String username;
    private String chatName;
    private String socketKey;

    private RecyclerView recyclerView;
    private MessageAdapter adapter;
    private EditText messageInput;
    private ImageButton sendButton;
    private ImageButton backButton;
    private TextView tvChatName;
    private TextView tvChatSubtitle;

    private final Gson gson = new Gson();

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

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);

        // Get intent extras
        chatType = getIntent().getStringExtra(EXTRA_CHAT_TYPE);
        roomId = getIntent().getLongExtra(EXTRA_ROOM_ID, -1L);
        username = getIntent().getStringExtra(EXTRA_USERNAME);
        chatName = getIntent().getStringExtra(EXTRA_CHAT_NAME);

        // Set defaults if extras are missing
        if (chatType == null || chatType.trim().isEmpty()) {
            chatType = "team";
        }

        if (username == null || username.trim().isEmpty()) {
            username = "unknown";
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
        tvChatSubtitle.setText(formatSubtitle(chatType, roomId));

        // Setup RecyclerView
        adapter = new MessageAdapter();
        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        layoutManager.setStackFromEnd(true);
        recyclerView.setLayoutManager(layoutManager);
        recyclerView.setAdapter(adapter);

        backButton.setOnClickListener(v -> finish());
        sendButton.setOnClickListener(v -> sendCurrentMessage());

        // Connect to WebSocket
        Intent serviceIntent = new Intent(this, WebSocketService.class);
        serviceIntent.setAction(WebSocketService.ACTION_CONNECT);
        serviceIntent.putExtra(WebSocketService.EXTRA_KEY, socketKey);
        serviceIntent.putExtra(
                WebSocketService.EXTRA_URL,
                buildSocketUrl(chatType, roomId, username)
        );
        startService(serviceIntent);
    }

    @Override
    protected void onStart() {
        super.onStart();
        ChatManager.getInstance().addListener(messageListener);
    }

    @Override
    protected void onStop() {
        super.onStop();
        ChatManager.getInstance().removeListener(messageListener);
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
     * Reads the message from input field, builds a payload, and sends it via WebSocketService.
     */
    private void sendCurrentMessage() {
        String text = messageInput.getText().toString().trim();
        if (text.isEmpty()) {
            return;
        }

        ChatMessagePayload payload = new ChatMessagePayload(
                chatType,
                roomId,
                username,
                text,
                null
        );

        String json = gson.toJson(payload);

        Intent sendIntent = new Intent(this, WebSocketService.class);
        sendIntent.setAction(WebSocketService.ACTION_SEND_MESSAGE);
        sendIntent.putExtra(WebSocketService.EXTRA_KEY, socketKey);
        sendIntent.putExtra(WebSocketService.EXTRA_MESSAGE, json);
        startService(sendIntent);

        messageInput.setText("");
    }

    /**
     * Constructs the WebSocket URL for the specific chat room and user.
     * @param chatType The type of chat.
     * @param roomId The room ID.
     * @param username The username of the participant.
     * @return The formatted WebSocket URL.
     */
    private String buildSocketUrl(String chatType, long roomId, String username) {
        return "ws://10.0.2.2:8080/chat/" + chatType + "/" + roomId + "/" + username;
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
            return typeLabel + " • Room " + roomId;
        }

        return typeLabel;
    }
}