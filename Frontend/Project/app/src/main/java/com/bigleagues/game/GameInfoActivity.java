package com.bigleagues.game;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.bigleagues.R;

public class GameInfoActivity extends AppCompatActivity {

    TextView headingText, teamsText;
    EditText locationText, dateText, timeText, statusText;
    Button backButton, saveButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_game_info);

        // Initializing UI components
//        headingText = findViewById(R.id.txt_gameinfo_header);
//
//        backButton = findViewById(R.id.btn_back);


    }
}
