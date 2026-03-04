package com.bigleagues.league.ui;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.RecyclerView;

import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import com.bigleagues.R;
import com.google.android.material.button.MaterialButton;

public class LeagueActivity extends AppCompatActivity {
    private TextView tvLeagueName, tvLeagueMeta, tvLeagueStatus;
    private TextView tvGameMatchup, tvGameDetails;
    private MaterialButton btnGameDetails, btnLeagueChat, btnViewMembers, btnSeeAllMembers;
    private RecyclerView rvMembersPreview;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_league);

        bindViews();
        bindButtons();


    }

    private void bindButtons() {
        btnGameDetails.setOnClickListener(v -> {
            // goes to view game
            Toast.makeText(this, "Open game details", Toast.LENGTH_SHORT).show();
        });

        btnLeagueChat.setOnClickListener(v -> {
            // goes to the league chat
            Toast.makeText(this, "Open league chat", Toast.LENGTH_SHORT).show();
        });

        btnViewMembers.setOnClickListener(v -> {
            // goes to the members list
            Toast.makeText(this, "Open members list", Toast.LENGTH_SHORT).show();
        });

        btnSeeAllMembers.setOnClickListener(v -> {
            // same as above
            Toast.makeText(this, "See all members", Toast.LENGTH_SHORT).show();
        });
    }
    private void bindViews() {
        tvLeagueName = findViewById(R.id.tvLeagueName);
        tvLeagueMeta = findViewById(R.id.tvLeagueMeta);
        tvLeagueStatus = findViewById(R.id.tvLeagueStatus);

        tvGameMatchup = findViewById(R.id.tvGameMatchup);
        tvGameDetails = findViewById(R.id.tvGameDetails);

        btnGameDetails = findViewById(R.id.btnGameDetails);
        btnLeagueChat = findViewById(R.id.btnLeagueChat);
        btnViewMembers = findViewById(R.id.btnViewMembers);
        btnSeeAllMembers = findViewById(R.id.btnSeeAllMembers);

        rvMembersPreview = findViewById(R.id.rvMembersPreview);
    }
 }
