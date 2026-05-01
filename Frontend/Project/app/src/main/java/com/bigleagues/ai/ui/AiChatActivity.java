package com.bigleagues.ai.ui;

import android.content.Intent;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import android.util.Log;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bigleagues.R;
import com.bigleagues.ai.AiMessage;
import com.bigleagues.ai.AiService;
import com.bigleagues.ai.AiStreamListener;
import com.bigleagues.chat.model.Message;
import com.bigleagues.chat.ui.MessageAdapter;
import com.bigleagues.data.SessionManager;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.Locale;

public class AiChatActivity extends AppCompatActivity {
    private static final String TAG = "AiChatActivity";

    private RecyclerView recyclerView;
    private MessageAdapter adapter;
    private EditText messageInput;
    private ImageButton sendButton;
    private ImageButton backButton;
    private TextView tvChatName;
    private TextView tvChatSubtitle;
    private MaterialButton btnModeVoice;
    private MaterialButton btnModeText;
    private MaterialButton btnVoiceAction;
    private MaterialButton btnReset;

    private AiService aiService;
    private TextToSpeech textToSpeech;
    private ActivityResultLauncher<Intent> speechLauncher;

    private AiMessage currentStreaming;
    private boolean voiceMode = true;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ai_chat);

        aiService = new AiService(this);

        initViews();
        initMessages();
        initSpeech();
        bindListeners();
        renderMode();

        if (getIntent().getBooleanExtra("startVoice", true)) {
            beginVoiceCapture();
        }
    }

    private void initViews() {
        recyclerView = findViewById(R.id.recyclerMessages);
        messageInput = findViewById(R.id.etMessage);
        sendButton = findViewById(R.id.btnSend);
        backButton = findViewById(R.id.btnBack);
        tvChatName = findViewById(R.id.tvChatName);
        tvChatSubtitle = findViewById(R.id.tvChatSubtitle);
        btnModeVoice = findViewById(R.id.btnModeVoice);
        btnModeText = findViewById(R.id.btnModeText);
        btnVoiceAction = findViewById(R.id.btnVoiceAction);
        btnReset = findViewById(R.id.btnReset);

        tvChatName.setText("Big Leagues AI");
        tvChatSubtitle.setText("Voice-first assistant");
    }

    private void initMessages() {
        adapter = new MessageAdapter();

        SessionManager sessionManager = new SessionManager(this);
        String username = sessionManager.getUsername();
        adapter.setCurrentUsername((username == null || username.isBlank()) ? "You" : username);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);
    }

    private void initSpeech() {
        textToSpeech = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                textToSpeech.setLanguage(Locale.US);
            }
        });

        speechLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() != RESULT_OK || result.getData() == null) {
                        Toast.makeText(this, "Voice input canceled", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    ArrayList<String> results = result.getData().getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
                    if (results == null || results.isEmpty()) {
                        Toast.makeText(this, "Did not catch that", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    String prompt = results.get(0);
                    sendPrompt(prompt, true);
                });
    }

    private void bindListeners() {
        backButton.setOnClickListener(v -> finish());
        sendButton.setOnClickListener(v -> {
            String text = messageInput.getText().toString().trim();
            if (text.isEmpty()) {
                return;
            }
            messageInput.setText("");
            sendPrompt(text, false);
        });

        btnModeVoice.setOnClickListener(v -> {
            voiceMode = true;
            renderMode();
        });

        btnModeText.setOnClickListener(v -> {
            voiceMode = false;
            renderMode();
        });

        btnVoiceAction.setOnClickListener(v -> beginVoiceCapture());

        btnReset.setOnClickListener(v -> {
            adapter.setMessages(new ArrayList<>());
            aiService.resetConversation();
            Toast.makeText(this, "AI conversation reset", Toast.LENGTH_SHORT).show();
        });
    }

    private void renderMode() {
        btnModeVoice.setEnabled(!voiceMode);
        btnModeText.setEnabled(voiceMode);
        btnVoiceAction.setEnabled(voiceMode);
    }

    private void beginVoiceCapture() {
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.US.toLanguageTag());
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Ask Big Leagues AI");

        try {
            speechLauncher.launch(intent);
        } catch (Exception e) {
            Toast.makeText(this, "Voice recognition unavailable", Toast.LENGTH_LONG).show();
        }
    }

    private void sendPrompt(String prompt, boolean fromVoice) {
        Log.d(TAG, "Sending AI prompt. fromVoice=" + fromVoice + " chars=" + prompt.length());
        addMessage("You", prompt);

        currentStreaming = new AiMessage("assistant", "", true);
        int assistantIndex = addMessage("Assistant", "...");

        aiService.streamResponse(prompt, new AiStreamListener() {
            @Override
            public void onToken(String token) {
                runOnUiThread(() -> {
                    currentStreaming.setContent(currentStreaming.getContent() + token);
                    updateMessage(assistantIndex, currentStreaming.getContent());
                });
            }

            @Override
            public void onDone(String fullResponse) {
                runOnUiThread(() -> {
                    Log.d(TAG, "AI response complete. chars="
                            + (fullResponse == null ? 0 : fullResponse.length()));
                    String spoken = (fullResponse == null || fullResponse.trim().isEmpty())
                            ? "Sorry, I do not have a response right now."
                            : fullResponse;
                    currentStreaming.setStreaming(false);
                    updateMessage(assistantIndex, spoken);
                    if (fromVoice && textToSpeech != null) {
                        textToSpeech.speak(spoken, TextToSpeech.QUEUE_FLUSH, null, "ai-reply");
                    }
                });
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> {
                    Log.e(TAG, "AI response error: " + message);
                    String errorText = (message == null || message.trim().isEmpty())
                            ? "Sorry, there is a problem right now."
                            : message;
                    updateMessage(assistantIndex, "Error: " + errorText);
                    if (fromVoice && textToSpeech != null) {
                        textToSpeech.speak(errorText, TextToSpeech.QUEUE_FLUSH, null, "ai-error");
                    }
                });
            }
        });
    }

    private int addMessage(String username, String content) {
        Message message = new Message(null, "AI", 0L, username, content, null, null);
        adapter.addMessage(message);
        recyclerView.scrollToPosition(adapter.getItemCount() - 1);
        return adapter.getItemCount() - 1;
    }

    private void updateMessage(int index, String content) {
        if (index < 0 || index >= adapter.getMessages().size()) {
            return;
        }

        Message prior = adapter.getMessages().get(index);
        Message updated = new Message(
                prior.getId(),
                prior.getChatType(),
                prior.getRoomId(),
                prior.getUsername(),
                content,
                prior.getSent(),
                prior.getRecipientUsername());

        adapter.getMessages().set(index, updated);
        adapter.notifyItemChanged(index);
        recyclerView.scrollToPosition(adapter.getItemCount() - 1);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (textToSpeech != null) {
            textToSpeech.stop();
            textToSpeech.shutdown();
        }
    }
}
