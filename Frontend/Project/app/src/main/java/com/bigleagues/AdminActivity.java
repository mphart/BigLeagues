package com.bigleagues;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.view.View;
import android.widget.EditText;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.bigleagues.auth.LoginActivity;
import com.bigleagues.data.PermissionBits;
import com.bigleagues.data.SessionManager;
import com.bigleagues.game.ui.GamesActivity;
import com.bigleagues.league.ui.CreateLeagueActivity;
import com.bigleagues.league.ui.LeagueActivity;
import com.bigleagues.profile.EditUserActivity;
import com.bigleagues.team.ui.CreateTeamActivity;
import com.bigleagues.team.ui.TeamActivity;
import com.google.android.material.card.MaterialCardView;

public class AdminActivity extends AppCompatActivity {

    MaterialCardView cardProfile, cardLeague, cardGames, cardCreateLeague, cardCreateTeam, cardViewTeam;
    private Button logoutBtn;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin);
        sessionManager = new SessionManager(this);
        if (!sessionManager.hasPermission(PermissionBits.Role.ADMIN)) {
            Toast.makeText(this, "Admin tools require admin permission", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        cardProfile = findViewById(R.id.cardProfile);
        cardLeague = findViewById(R.id.cardLeague);
        cardGames = findViewById(R.id.cardGames);
        cardCreateLeague = findViewById(R.id.cardCreateLeague);
        cardCreateTeam = findViewById(R.id.cardCreateTeam);
        cardViewTeam = findViewById(R.id.cardViewTeam);
        logoutBtn = findViewById(R.id.btnLogout);
        applyPermissionVisibility();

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

    private void applyPermissionVisibility() {
        cardCreateLeague.setVisibility(sessionManager.hasPermission(PermissionBits.Role.CREATE_LEAGUE) ? View.VISIBLE : View.GONE);
        cardCreateTeam.setVisibility(sessionManager.hasPermission(PermissionBits.Role.CREATE_TEAM) ? View.VISIBLE : View.GONE);
        cardGames.setVisibility(sessionManager.hasPermission(PermissionBits.Role.VIEW_GAME, PermissionBits.Role.CREATE_GAME) ? View.VISIBLE : View.GONE);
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

}
