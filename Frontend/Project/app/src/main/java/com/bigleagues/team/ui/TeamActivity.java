package com.bigleagues.team.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.bigleagues.R;
import com.bigleagues.team.TeamService;
import com.bigleagues.team.model.Team;
import com.google.android.material.button.MaterialButton;

/**
 * Activity for displaying details about a specific team.
 */
public class TeamActivity extends AppCompatActivity {
    public static final String EXTRA_TEAM_NAME = "TEAM_NAME";

    private TextView tvTeamName, tvTeamSport, tvTeamLeague, tvTeamStatus;
    private MaterialButton btnJoinTeam, btnEditTeam;
    private TeamService service;
    private Team currentTeam;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_team);

        service = new TeamService(this);
        bindViews();
        setupPlaceholderClickListeners();

        String teamName = getIntent().getStringExtra(EXTRA_TEAM_NAME);
        if (TextUtils.isEmpty(teamName)) {
            Toast.makeText(this, "Missing team name", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        loadTeam(teamName);
    }

    /**
     * Binds UI components from the layout.
     */
    private void bindViews() {
        tvTeamName = findViewById(R.id.tvTeamName);
        tvTeamSport = findViewById(R.id.tvTeamSport);
        tvTeamLeague = findViewById(R.id.tvTeamLeague);
        tvTeamStatus = findViewById(R.id.tvTeamStatus);
        btnJoinTeam = findViewById(R.id.btnJoinTeam);
        btnEditTeam = findViewById(R.id.btnEditTeam);
    }

    /**
     * Sets up click listeners that do not depend on loaded team data yet.
     */
    private void setupPlaceholderClickListeners() {
        btnJoinTeam.setOnClickListener(v ->
                Toast.makeText(this, "Join team clicked", Toast.LENGTH_SHORT).show());

        btnEditTeam.setOnClickListener(v -> {
            if (currentTeam == null || currentTeam.id == null) {
                Toast.makeText(this, "Team data is still loading", Toast.LENGTH_SHORT).show();
                return;
            }

            Intent intent = new Intent(TeamActivity.this, UpdateTeamActivity.class);
            intent.putExtra(UpdateTeamActivity.EXTRA_TEAM_ID, currentTeam.id);
            intent.putExtra(UpdateTeamActivity.EXTRA_TEAM_NAME, currentTeam.name);
            intent.putExtra(UpdateTeamActivity.EXTRA_TEAM_SPORT, currentTeam.sport);
            if (currentTeam.leagueId != null) {
                intent.putExtra(UpdateTeamActivity.EXTRA_LEAGUE_ID, currentTeam.leagueId);
            }
            startActivity(intent);
        });
    }

    /**
     * Fetches team data by name and updates the UI.
     * @param teamName The backend teamName path value.
     */
    private void loadTeam(String teamName) {
        renderLoading(teamName);

        service.getTeamByName(teamName, new TeamService.Callback<Team>() {
            @Override
            public void onSuccess(Team team) {
                currentTeam = team;
                Log.d("TEAM", "Loaded team: " + team);
                renderTeam(team);
            }

            @Override
            public void onError(int statusCode, String message) {
                Log.e("TEAM", "Error " + statusCode + ": " + message);
                tvTeamStatus.setText("Unable to load team");
                Toast.makeText(TeamActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    /**
     * Shows a simple loading state while the request is in flight.
     * @param teamName The team name passed into the activity.
     */
    private void renderLoading(String teamName) {
        tvTeamName.setText(teamName);
        tvTeamSport.setText("Sport: Loading...");
        tvTeamLeague.setText("League: Loading...");
        tvTeamStatus.setText("Loading team...");
    }

    /**
     * Populates the UI with the fetched team data.
     * @param team The fetched team.
     */
    private void renderTeam(Team team) {
        tvTeamName.setText(team.name != null ? team.name : "Team");
        tvTeamSport.setText("Sport: " + (team.sport != null ? team.sport : "N/A"));
        tvTeamLeague.setText("League ID: " + (team.leagueId != null ? team.leagueId : "N/A"));
        tvTeamStatus.setText("Team ID: " + (team.id != null ? team.id : "N/A"));
    }
}
