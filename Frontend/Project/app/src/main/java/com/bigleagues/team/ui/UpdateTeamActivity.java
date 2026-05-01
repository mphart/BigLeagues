package com.bigleagues.team.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import com.bigleagues.base.BaseAuthenticatedActivity;

import com.bigleagues.HomeActivity;
import com.bigleagues.R;
import com.bigleagues.team.TeamService;
import com.bigleagues.team.model.Team;

/**
 * Simple form for updating an existing team name and sport.
 */
public class UpdateTeamActivity extends BaseAuthenticatedActivity {
    public static final String EXTRA_TEAM_ID = "TEAM_ID";
    public static final String EXTRA_TEAM_NAME = "TEAM_NAME";
    public static final String EXTRA_TEAM_SPORT = "TEAM_SPORT";
    public static final String EXTRA_LEAGUE_ID = "LEAGUE_ID";

    private EditText nameEdt, sportEdt;
    private TextView leagueIdView;
    private Button btnSave;
    private long teamId;
    private long leagueId;
    private TeamService service;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_update_team);

        service = new TeamService(this);
        bindViews();
        populateFromIntent();
        btnSave.setOnClickListener(v -> saveTeam());
        findViewById(R.id.btn_cancel_team).setOnClickListener(v -> finish());
    }

    private void bindViews() {
        nameEdt = findViewById(R.id.update_team_name);
        sportEdt = findViewById(R.id.update_team_sport);
        leagueIdView = findViewById(R.id.update_team_league_id);
        btnSave = findViewById(R.id.btn_save_team);
    }

    private void populateFromIntent() {
        teamId = getIntent().getLongExtra(EXTRA_TEAM_ID, -1);
        leagueId = getIntent().getLongExtra(EXTRA_LEAGUE_ID, -1);

        String teamName = getIntent().getStringExtra(EXTRA_TEAM_NAME);
        String teamSport = getIntent().getStringExtra(EXTRA_TEAM_SPORT);

        nameEdt.setText(teamName);
        sportEdt.setText(teamSport);
        leagueIdView.setText("League ID: " + (leagueId != -1 ? leagueId : "N/A"));
    }

    private void saveTeam() {
        String teamName = nameEdt.getText().toString().trim();
        String sport = sportEdt.getText().toString().trim();

        if (teamId == -1) {
            Toast.makeText(this, "Invalid team", Toast.LENGTH_LONG).show();
            return;
        }

        if (TextUtils.isEmpty(teamName)) {
            nameEdt.setError("Team name cannot be empty");
            nameEdt.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(sport)) {
            sportEdt.setError("Sport cannot be empty");
            sportEdt.requestFocus();
            return;
        }

        service.updateTeam(teamId, teamName, sport, new TeamService.Callback<Team>() {
            @Override
            public void onSuccess(Team team) {
                Toast.makeText(UpdateTeamActivity.this, "Team updated!", Toast.LENGTH_SHORT).show();
                startActivity(new Intent(UpdateTeamActivity.this, HomeActivity.class));
            }

            @Override
            public void onError(int statusCode, String message) {
                Toast.makeText(UpdateTeamActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }
}

