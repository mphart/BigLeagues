package com.bigleagues.base;

import android.content.Intent;
import android.os.Bundle;
import android.graphics.Outline;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageButton;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.bigleagues.ai.ui.AiChatActivity;

public abstract class BaseAuthenticatedActivity extends AppCompatActivity {

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    @Override
    protected void onPostCreate(@Nullable Bundle savedInstanceState) {
        super.onPostCreate(savedInstanceState);
        attachAiButton();
    }

    private void attachAiButton() {
        ViewGroup root = findViewById(android.R.id.content);
        if (root == null || root.getChildCount() == 0) {
            return;
        }

        View existing = root.findViewWithTag("global_ai_button");
        if (existing != null) {
            return;
        }

        ImageButton button = new ImageButton(this);
        button.setTag("global_ai_button");
        button.setImageResource(com.bigleagues.R.drawable.ic_ai_button);
        button.setBackgroundResource(com.bigleagues.R.drawable.bg_ai_round_button);
        button.setScaleType(ImageButton.ScaleType.CENTER_CROP);
        button.setAdjustViewBounds(true);
        int iconPadding = dp(2);
        button.setPadding(iconPadding, iconPadding, iconPadding, iconPadding);
        button.setContentDescription("Open AI assistant");

        int size = dp(64);
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(size, size);
        params.gravity = Gravity.BOTTOM | Gravity.END;
        params.bottomMargin = dp(24);
        params.rightMargin = dp(16);

        button.setLayoutParams(params);
        button.setClipToOutline(true);
        button.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setOval(0, 0, view.getWidth(), view.getHeight());
            }
        });
        button.setOnClickListener(v -> openAiAssistant());

        root.addView(button);
    }

    protected void openAiAssistant() {
        Intent intent = new Intent(this, AiChatActivity.class);
        intent.putExtra("startVoice", true);
        startActivity(intent);
    }

    private int dp(int value) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                value,
                getResources().getDisplayMetrics());
    }
}
