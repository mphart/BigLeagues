package com.bigleagues.base;

import android.content.Intent;
import android.os.Bundle;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.bigleagues.ai.ui.AiChatActivity;

public abstract class BaseAuthenticatedActivity extends AppCompatActivity {

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    protected void openAiAssistant() {
        Intent intent = new Intent(this, AiChatActivity.class);
        intent.putExtra("startVoice", true);
        startActivity(intent);
    }
}
