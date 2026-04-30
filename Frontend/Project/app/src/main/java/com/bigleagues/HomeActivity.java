package com.bigleagues;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.bigleagues.game.ui.GamesActivity;
import com.bigleagues.league.ui.LeagueActivity;
import com.bigleagues.navigation.BottomNavHelper;
import com.bigleagues.team.ui.TeamActivity;
import com.google.android.material.card.MaterialCardView;

public class HomeActivity extends AppCompatActivity {
    private static final long SAMPLE_LEAGUE_ID = 1L;
    private static final String SAMPLE_TEAM_NAME = "Hawks";

    private MaterialCardView cardMyLeague, cardUpcomingGames, cardMyTeam, cardDiscoverLeague;
    private TextView tvWelcome;
    private Button btnAdminTools;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        bindViews();
        setupContent();
        setupClickListeners();
        BottomNavHelper.setup(this, BottomNavHelper.TAB_HOME);
    }

    private void bindViews() {
        tvWelcome = findViewById(R.id.tvWelcome);
        cardMyLeague = findViewById(R.id.cardMyLeague);
        cardUpcomingGames = findViewById(R.id.cardUpcomingGames);
        cardMyTeam = findViewById(R.id.cardMyTeam);
        cardDiscoverLeague = findViewById(R.id.cardDiscoverLeague);
        btnAdminTools = findViewById(R.id.btnAdminTools);
    }

    private void setupContent() {
        tvWelcome.setText("Welcome to Big Leagues");
    }

    private void setupClickListeners() {
        cardMyLeague.setOnClickListener(v -> {
            Intent intent = new Intent(this, LeagueActivity.class);
            intent.putExtra("LEAGUE_ID", SAMPLE_LEAGUE_ID);
            startActivity(intent);
        });

        cardUpcomingGames.setOnClickListener(v -> {
            Intent intent = new Intent(this, GamesActivity.class);
            intent.putExtra("LEAGUE_ID", SAMPLE_LEAGUE_ID);
            startActivity(intent);
        });

        cardMyTeam.setOnClickListener(v -> {
            Intent intent = new Intent(this, TeamActivity.class);
            intent.putExtra(TeamActivity.EXTRA_TEAM_NAME, SAMPLE_TEAM_NAME);
            startActivity(intent);
        });

        cardDiscoverLeague.setOnClickListener(v -> {
            Intent intent = new Intent(this, LeagueActivity.class);
            intent.putExtra("LEAGUE_ID", SAMPLE_LEAGUE_ID);
            startActivity(intent);
        });

        btnAdminTools.setOnClickListener(v -> startActivity(new Intent(this, AdminActivity.class)));
    }
}
