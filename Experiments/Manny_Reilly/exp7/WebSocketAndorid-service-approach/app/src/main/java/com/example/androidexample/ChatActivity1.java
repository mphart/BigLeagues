package com.example.androidexample;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;

import androidx.appcompat.app.AppCompatActivity;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

public class ChatActivity1 extends AppCompatActivity {

    private Button sendBtn, backMainBtn;
    private EditText msgEtx;
    private RecyclerView rvChat;
    private ChatMessageAdapter adapter;
    private ArrayList<ChatMessage> messageList;

    private static final String TAG = "ChatActivity1";
    private static final String ROOM_KEY = "chat1";
    private static final String USERNAME = "Manny"; // Placeholder: replace with real logged-in username later

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat1);

        /* initialize UI elements */
        sendBtn = findViewById(R.id.sendBtn);
        backMainBtn = findViewById(R.id.backMainBtn);
        msgEtx = findViewById(R.id.msgEdt);
        rvChat = findViewById(R.id.rv_chat);

        /* setup RecyclerView */
        messageList = new ArrayList<>();
        adapter = new ChatMessageAdapter(messageList);
        rvChat.setLayoutManager(new LinearLayoutManager(this));
        rvChat.setAdapter(adapter);

        /* send button listener */
        sendBtn.setOnClickListener(v -> {
            String messageText = msgEtx.getText().toString().trim();
            if (messageText.isEmpty()) {
                return;
            }

            String currentTime = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date());

            try {
                // Construct JSON message
                JSONObject jsonMessage = new JSONObject();
                jsonMessage.put("type", "chat");
                jsonMessage.put("room", ROOM_KEY);
                jsonMessage.put("sender", USERNAME);
                jsonMessage.put("message", messageText);
                jsonMessage.put("time", currentTime);

                // Broadcast JSON to WebSocketService
                Intent intent = new Intent("SendWebSocketMessage");
                intent.putExtra("key", ROOM_KEY);
                intent.putExtra("message", jsonMessage.toString());
                LocalBroadcastManager.getInstance(this).sendBroadcast(intent);

                // Immediately add to UI
                ChatMessage myMsg = new ChatMessage(USERNAME, messageText, currentTime, true, "chat");
                addMessageToChat(myMsg);

                msgEtx.setText("");
            } catch (JSONException e) {
                Log.e(TAG, "Error creating JSON message", e);
            }
        });

        /* back button listener */
        backMainBtn.setOnClickListener(view -> {
            Intent intent = new Intent(this, MainActivity.class);
            startActivity(intent);
            finish();
        });
    }

    private void addMessageToChat(ChatMessage message) {
        runOnUiThread(() -> {
            adapter.addMessage(message);
            rvChat.scrollToPosition(messageList.size() - 1);
        });
    }

    // For receiving messages
    private BroadcastReceiver messageReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String key = intent.getStringExtra("key");
            if (ROOM_KEY.equals(key)) {
                String rawMessage = intent.getStringExtra("message");
                try {
                    // Fix: Handle cases where the server prefixes the JSON with "User: "
                    String jsonString = rawMessage;
                    if (rawMessage != null && !rawMessage.startsWith("{") && rawMessage.contains("{")) {
                        jsonString = rawMessage.substring(rawMessage.indexOf("{"));
                    }

                    JSONObject json = new JSONObject(jsonString);
                    String sender = json.optString("sender", "Unknown");
                    String messageText = json.optString("message", "");
                    String time = json.optString("time", "");
                    String type = json.optString("type", "chat");

                    // Ignore if it's our own message being echoed back
                    if (!USERNAME.equals(sender)) {
                        ChatMessage receivedMsg = new ChatMessage(sender, messageText, time, false, type);
                        addMessageToChat(receivedMsg);
                    }
                } catch (JSONException e) {
                    // Fallback for non-JSON messages
                    ChatMessage fallbackMsg = new ChatMessage("Unknown", rawMessage, "", false, "chat");
                    addMessageToChat(fallbackMsg);
                }
            }
        }
    };

    @Override
    protected void onStart() {
        super.onStart();
        LocalBroadcastManager.getInstance(this).registerReceiver(messageReceiver,
                new IntentFilter("WebSocketMessageReceived"));
    }

    @Override
    protected void onStop() {
        super.onStop();
        LocalBroadcastManager.getInstance(this).unregisterReceiver(messageReceiver);
    }
}
