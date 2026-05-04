package com.bigleagues;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.bigleagues.auth.LoginActivity;
import com.bigleagues.data.SessionManager;
import com.bigleagues.game.ui.GamesActivity;
import com.bigleagues.league.ui.CreateLeagueActivity;
import com.bigleagues.league.ui.LeagueActivity;
import com.bigleagues.profile.EditUserActivity;
import com.bigleagues.team.ui.CreateTeamActivity;
import com.bigleagues.team.ui.TeamActivity;
import com.bigleagues.stream.ui.HostStreamActivity;
import com.bigleagues.stream.ui.ViewStreamActivity;
import com.google.android.material.card.MaterialCardView;

public class AdminActivity extends AppCompatActivity {

    MaterialCardView cardProfile, cardLeague, cardGames, cardCreateLeague, cardCreateTeam, cardViewTeam, cardStream, cardWatch;
    private Button logoutBtn;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin);
        sessionManager = new SessionManager(this);

        cardProfile = findViewById(R.id.cardProfile);
        cardLeague = findViewById(R.id.cardLeague);
        cardGames = findViewById(R.id.cardGames);
        cardCreateLeague = findViewById(R.id.cardCreateLeague);
        cardStream = findViewById(R.id.cardStream);
        cardWatch = findViewById(R.id.cardWatch);
        cardCreateTeam = findViewById(R.id.cardCreateTeam);
        cardViewTeam = findViewById(R.id.cardViewTeam);
        logoutBtn = findViewById(R.id.btnLogout);

        logoutBtn.setOnClickListener(v -> logoutAndNavigateToLogin());

        cardProfile.setOnClickListener(v ->
                startActivity(new Intent(this, EditUserActivity.class)));

        cardLeague.setOnClickListener(v ->
                promptForLeagueId("Open League", leagueId -> {
                    Intent intent = new Intent(this, LeagueActivity.class);
                    intent.putExtra("LEAGUE_ID", leagueId);
                    startActivity(intent);
                }));

        cardGames.setOnClickListener(v ->
                promptForLeagueId("Open Games Dashboard", leagueId -> {
                    Intent intent = new Intent(this, GamesActivity.class);
                    intent.putExtra("LEAGUE_ID", leagueId);
                    startActivity(intent);
                }));

        cardCreateLeague.setOnClickListener(v ->
                startActivity(new Intent(this, CreateLeagueActivity.class)));

        cardStream.setOnClickListener(v ->
                promptForStreamIds("Host Stream", (leagueId, streamId) -> {
                    Intent intent = new Intent(this, HostStreamActivity.class);
                    intent.putExtra(HostStreamActivity.EXTRA_LEAGUE_ID, leagueId);
                    intent.putExtra(HostStreamActivity.EXTRA_STREAM_ID, streamId);
                    startActivity(intent);
                }));

        cardWatch.setOnClickListener(v ->
                promptForStreamIds("Watch Stream", (leagueId, streamId) -> {
                    Intent intent = new Intent(this, ViewStreamActivity.class);
                    intent.putExtra(ViewStreamActivity.EXTRA_LEAGUE_ID, leagueId);
                    intent.putExtra(ViewStreamActivity.EXTRA_STREAM_ID, streamId);
                    startActivity(intent);
                }));

        cardCreateTeam.setOnClickListener(v ->
                promptForLeagueId("Create Team", leagueId -> {
                    Intent intent = new Intent(this, CreateTeamActivity.class);
                    intent.putExtra(CreateTeamActivity.EXTRA_LEAGUE_ID, leagueId);
                    startActivity(intent);
                }));

        cardViewTeam.setOnClickListener(v ->
                promptForTeamId("View Team", teamId -> {
                    Intent intent = new Intent(this, TeamActivity.class);
                    intent.putExtra(TeamActivity.EXTRA_TEAM_ID, teamId);
                    startActivity(intent);
                }));
    }

    private void logoutAndNavigateToLogin() {
        sessionManager.clearSession();
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private interface LeagueIdCallback {
        void onSubmit(long leagueId);
    }

    private interface TeamIdCallback {
        void onSubmit(long teamId);
    }

    private interface StreamIdsCallback {
        void onSubmit(long leagueId, long streamId);
    }

    private void promptForLeagueId(String title, LeagueIdCallback callback) {
        EditText input = new EditText(this);
        input.setHint("League ID");
        input.setInputType(InputType.TYPE_CLASS_NUMBER);

        new AlertDialog.Builder(this)
                .setTitle(title)
                .setView(input)
                .setPositiveButton("Open", (dialog, which) -> {
                    String value = input.getText().toString().trim();
                    if (TextUtils.isEmpty(value)) {
                        Toast.makeText(this, "League ID is required", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    try {
                        long leagueId = Long.parseLong(value);
                        if (leagueId <= 0) {
                            Toast.makeText(this, "League ID must be greater than 0", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        callback.onSubmit(leagueId);
                    } catch (NumberFormatException e) {
                        Toast.makeText(this, "Invalid league ID", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void promptForTeamId(String title, TeamIdCallback callback) {
        EditText input = new EditText(this);
        input.setHint("Team ID");
        input.setInputType(InputType.TYPE_CLASS_NUMBER);

        new AlertDialog.Builder(this)
                .setTitle(title)
                .setView(input)
                .setPositiveButton("Open", (dialog, which) -> {
                    String value = input.getText().toString().trim();
                    if (TextUtils.isEmpty(value)) {
                        Toast.makeText(this, "Team ID is required", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    try {
                        long teamId = Long.parseLong(value);
                        if (teamId <= 0) {
                            Toast.makeText(this, "Team ID must be greater than 0", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        callback.onSubmit(teamId);
                    } catch (NumberFormatException e) {
                        Toast.makeText(this, "Invalid team ID", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void promptForStreamIds(String title, StreamIdsCallback callback) {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        int padding = (int) (16 * getResources().getDisplayMetrics().density);
        layout.setPadding(padding, 0, padding, 0);

        EditText leagueIdInput = new EditText(this);
        leagueIdInput.setHint("League ID");
        leagueIdInput.setInputType(InputType.TYPE_CLASS_NUMBER);
        layout.addView(leagueIdInput);

        EditText streamIdInput = new EditText(this);
        streamIdInput.setHint("Stream ID");
        streamIdInput.setInputType(InputType.TYPE_CLASS_NUMBER);
        layout.addView(streamIdInput);

        new AlertDialog.Builder(this)
                .setTitle(title)
                .setView(layout)
                .setPositiveButton("Open", (dialog, which) -> {
                    String leagueValue = leagueIdInput.getText().toString().trim();
                    String streamValue = streamIdInput.getText().toString().trim();

                    if (TextUtils.isEmpty(leagueValue) || TextUtils.isEmpty(streamValue)) {
                        Toast.makeText(this, "League ID and Stream ID are required", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    try {
                        long leagueId = Long.parseLong(leagueValue);
                        long streamId = Long.parseLong(streamValue);
                        if (leagueId <= 0 || streamId <= 0) {
                            Toast.makeText(this, "IDs must be greater than 0", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        callback.onSubmit(leagueId, streamId);
                    } catch (NumberFormatException e) {
                        Toast.makeText(this, "Invalid IDs", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
