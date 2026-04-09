package com.bigleagues;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.bigleagues.game.ui.GamesActivity;
import com.bigleagues.league.ui.CreateLeagueActivity;
import com.bigleagues.league.ui.LeagueActivity;
import com.bigleagues.profile.EditUserActivity;
import com.bigleagues.team.ui.CreateTeamActivity;
import com.bigleagues.team.ui.TeamActivity;
import com.bigleagues.stream.ui.HostStreamActivity;
import com.bigleagues.stream.ui.ViewStreamActivity;
import com.google.android.material.card.MaterialCardView;

public class HomeActivity extends AppCompatActivity {

    private static final long CREATE_TEAM_LEAGUE_ID = 15L; // Hardcode the target league ID here for now.
    private static final String TEAM_VIEW_NAME = "Builders"; // Change this value to view a different team.

    MaterialCardView cardProfile, cardLeague, cardGames, cardCreateLeague, cardCreateTeam, cardViewTeam, cardStream, cardWatch;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        cardProfile = findViewById(R.id.cardProfile);
        cardLeague = findViewById(R.id.cardLeague);
        cardGames = findViewById(R.id.cardGames);
        cardCreateLeague = findViewById(R.id.cardCreateLeague);
        cardStream = findViewById(R.id.cardStream);
        cardWatch = findViewById(R.id.cardWatch);
        cardCreateTeam = findViewById(R.id.cardCreateTeam);
        cardViewTeam = findViewById(R.id.cardViewTeam);

        cardProfile.setOnClickListener(v ->
                startActivity(new Intent(this, EditUserActivity.class)));

        cardLeague.setOnClickListener(v -> {
            Intent intent = new Intent(this, LeagueActivity.class);
            intent.putExtra("LEAGUE_ID", 15L);
            startActivity(intent);
        });

        cardGames.setOnClickListener(v ->
                startActivity(new Intent(this, GamesActivity.class)));

        cardCreateLeague.setOnClickListener(v ->
                startActivity(new Intent(this, CreateLeagueActivity.class)));

        cardStream.setOnClickListener(v ->
                startActivity(new Intent(this, HostStreamActivity.class)));

        cardWatch.setOnClickListener(v ->
                startActivity(new Intent(this, ViewStreamActivity.class)));

        cardCreateTeam.setOnClickListener(v -> {
            Intent intent = new Intent(this, CreateTeamActivity.class);
            intent.putExtra(CreateTeamActivity.EXTRA_LEAGUE_ID, CREATE_TEAM_LEAGUE_ID);
            startActivity(intent);
        });

        cardViewTeam.setOnClickListener(v -> {
            Intent intent = new Intent(this, TeamActivity.class);
            intent.putExtra(TeamActivity.EXTRA_TEAM_NAME, TEAM_VIEW_NAME);
            startActivity(intent);
        });
    }
}
