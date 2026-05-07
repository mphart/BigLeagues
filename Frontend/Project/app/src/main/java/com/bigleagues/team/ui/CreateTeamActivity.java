package com.bigleagues.team.ui;

import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import com.bigleagues.base.BaseAuthenticatedActivity;

import com.bigleagues.R;
import com.bigleagues.team.TeamService;
import com.bigleagues.team.model.Team;

/**
 * Activity for creating a new team inside an existing league.
 */
public class CreateTeamActivity extends BaseAuthenticatedActivity {
    public static final String EXTRA_LEAGUE_ID = "LEAGUE_ID";
    public static final String EXTRA_TEAM_SPORT = "TEAM_SPORT";

    private EditText nameEdt, sportEdt;
    private Button submitBtn, cancelBtn;
    private long leagueId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_team);

        leagueId = getIntent().getLongExtra(EXTRA_LEAGUE_ID, -1);

        nameEdt = findViewById(R.id.team_name_edt);
        sportEdt = findViewById(R.id.team_sport_edt);
        submitBtn = findViewById(R.id.btn_submit_team);
        cancelBtn = findViewById(R.id.btn_cancel_team);

        String leagueSport = getIntent().getStringExtra(EXTRA_TEAM_SPORT);
        if (leagueSport != null && !leagueSport.trim().isEmpty()) {
            sportEdt.setText(leagueSport.trim());
        }

        submitBtn.setOnClickListener(v -> submitTeam());
        cancelBtn.setOnClickListener(v -> finish());
    }

    /**
     * Validates user input and sends a POST request to create the new team.
     */
    private void submitTeam() {
        String teamName = nameEdt.getText().toString().trim();
        String sport = sportEdt.getText().toString().trim();

        if (leagueId == -1) {
            Toast.makeText(this, "Missing league ID", Toast.LENGTH_LONG).show();
            Log.d("TEAM_CREATE", "Missing league ID extra");
            return;
        }

        if (TextUtils.isEmpty(teamName)) {
            nameEdt.setError("Enter a team name");
            nameEdt.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(sport)) {
            sportEdt.setError("Enter a sport");
            sportEdt.requestFocus();
            return;
        }

        TeamService service = new TeamService(this);
        service.createTeam(teamName, sport, leagueId, new TeamService.Callback<Team>() {
            @Override
            public void onSuccess(Team team) {
                Toast.makeText(CreateTeamActivity.this, "Team created!", Toast.LENGTH_SHORT).show();
                Log.d("TEAM_CREATE", "Created team: " + team);
                finish();
            }

            @Override
            public void onError(int statusCode, String message) {
                Toast.makeText(CreateTeamActivity.this, message, Toast.LENGTH_LONG).show();
                Log.d("TEAM_CREATE", "onError: " + statusCode + " " + message);
            }
        });
    }
}

