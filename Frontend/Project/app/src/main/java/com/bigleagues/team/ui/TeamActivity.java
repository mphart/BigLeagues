package com.bigleagues.team.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import com.bigleagues.base.BaseAuthenticatedActivity;

import com.bigleagues.R;
import com.bigleagues.chat.ui.ChatActivity;
import com.bigleagues.data.PermissionBits;
import com.bigleagues.data.SessionManager;
import com.bigleagues.navigation.BottomNavHelper;
import com.bigleagues.team.TeamService;
import com.bigleagues.team.model.Team;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

/**
 * Activity for displaying details about a specific team.
 */
public class TeamActivity extends BaseAuthenticatedActivity {
    public static final String EXTRA_TEAM_ID = "TEAM_ID";
    public static final String EXTRA_TEAM_NAME = "TEAM_NAME";

    private TextView tvTeamName, tvTeamSport, tvTeamLeague, tvTeamStatus, tvTeamMembers;
    private MaterialButton btnJoinTeam, btnEditTeam, btnTeamChat;
    private TeamService service;
    private SessionManager sessionManager;
    private Team currentTeam;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_team);

        service = new TeamService(this);
        sessionManager = new SessionManager(this);
        bindViews();
        BottomNavHelper.setup(this, BottomNavHelper.TAB_NONE);
        setupPlaceholderClickListeners();

        long teamId = getIntent().getLongExtra(EXTRA_TEAM_ID, -1);
        String teamName = getIntent().getStringExtra(EXTRA_TEAM_NAME);
        if (teamId <= 0 && TextUtils.isEmpty(teamName)) {
            Toast.makeText(this, "Missing team", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        if (teamId > 0) {
            loadTeam(teamId, teamName);
        } else {
            loadTeamByName(teamName);
        }
    }

    /**
     * Binds UI components from the layout.
     */
    private void bindViews() {
        tvTeamName = findViewById(R.id.tvTeamName);
        tvTeamSport = findViewById(R.id.tvTeamSport);
        tvTeamLeague = findViewById(R.id.tvTeamLeague);
        tvTeamStatus = findViewById(R.id.tvTeamStatus);
        tvTeamMembers = findViewById(R.id.tvTeamMembers);
        btnJoinTeam = findViewById(R.id.btnJoinTeam);
        btnEditTeam = findViewById(R.id.btnEditTeam);
        btnTeamChat = findViewById(R.id.btnTeamChat);
        btnEditTeam.setVisibility(sessionManager.hasPermission(PermissionBits.Role.MODIFY_TEAM) ? View.VISIBLE : View.GONE);
    }

    /**
     * Sets up click listeners that do not depend on loaded team data yet.
     */
    private void setupPlaceholderClickListeners() {
        btnJoinTeam.setOnClickListener(v -> {
            if (currentTeam == null || currentTeam.id == null) {
                Toast.makeText(this, "Team data is still loading", Toast.LENGTH_SHORT).show();
                return;
            }

            long userId = sessionManager.getUserId();
            if (userId < 0) {
                Toast.makeText(this, "Unable to join team: missing user session", Toast.LENGTH_LONG).show();
                return;
            }

            Long memberPermissions = PermissionBits.requires(PermissionBits.Role.VIEW_TEAM);
            service.addTeamMember(currentTeam.id, userId, memberPermissions, new TeamService.Callback<Void>() {
                @Override
                public void onSuccess(Void data) {
                    Toast.makeText(TeamActivity.this, "Joined team", Toast.LENGTH_SHORT).show();
                    btnJoinTeam.setEnabled(false);
                    btnJoinTeam.setText("Joined");
                }

                @Override
                public void onError(int statusCode, String message) {
                    Toast.makeText(TeamActivity.this, message, Toast.LENGTH_LONG).show();
                }
            });
        });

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

        btnTeamChat.setOnClickListener(v -> {
            if (currentTeam == null || currentTeam.id == null) {
                Toast.makeText(this, "Team data is still loading", Toast.LENGTH_SHORT).show();
                return;
            }

            Intent intent = new Intent(TeamActivity.this, ChatActivity.class);
            intent.putExtra(ChatActivity.EXTRA_CHAT_TYPE, "TEAM");
            intent.putExtra(ChatActivity.EXTRA_ROOM_ID, currentTeam.id);
            intent.putExtra(ChatActivity.EXTRA_CHAT_NAME, currentTeam.name);
            startActivity(intent);
        });
    }

    /**
     * Fetches team data by ID and updates the UI.
     * @param teamId The backend team ID path value.
     * @param fallbackName The team name to show while loading, if available.
     */
    private void loadTeam(long teamId, @Nullable String fallbackName) {
        renderLoading(!TextUtils.isEmpty(fallbackName) ? fallbackName : "Team #" + teamId);

        service.getTeam(teamId, new TeamService.Callback<Team>() {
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
     * Temporary compatibility path for older intents. The backend now supports
     * team lookup by ID, so new callers should pass {@link #EXTRA_TEAM_ID}.
     * @param teamName The legacy team name path value.
     */
    private void loadTeamByName(String teamName) {
        renderLoading(teamName);

        service.getTeamByName(teamName, new TeamService.Callback<Team>() {
            @Override
            public void onSuccess(Team team) {
                currentTeam = team;
                Log.d("TEAM", "Loaded team by legacy name: " + team);
                renderTeam(team);
            }

            @Override
            public void onError(int statusCode, String message) {
                Log.e("TEAM", "Legacy name load failed " + statusCode + ": " + message);
                tvTeamStatus.setText("Team lookup now requires a team ID");
                Toast.makeText(TeamActivity.this, "Open teams from Home or enter a team ID.", Toast.LENGTH_LONG).show();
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
        tvTeamMembers.setText("Members: Loading...");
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
        loadTeamMembers(team);
    }

    private void loadTeamMembers(Team team) {
        if (team == null || team.id == null) {
            tvTeamMembers.setText("Members: Unavailable");
            return;
        }

        service.getTeamMembers(team.id, new TeamService.Callback<List<com.bigleagues.league.model.User>>() {
            @Override
            public void onSuccess(List<com.bigleagues.league.model.User> users) {
                List<String> names = new ArrayList<>();
                if (users != null) {
                    for (com.bigleagues.league.model.User user : users) {
                        if (user == null) continue;
                        if (user.username != null && !user.username.trim().isEmpty()) {
                            names.add(user.username.trim());
                        } else if (user.name != null && !user.name.trim().isEmpty()) {
                            names.add(user.name.trim());
                        } else if (user.id != null) {
                            names.add("User #" + user.id);
                        }
                    }
                }

                if (names.isEmpty()) {
                    tvTeamMembers.setText("Members: No members found");
                } else {
                    tvTeamMembers.setText("Members: " + android.text.TextUtils.join(", ", names));
                }
            }

            @Override
            public void onError(int statusCode, String message) {
                Log.w("TEAM_MEMBERS_GET", "Failed to load members for team " + team.id + " status=" + statusCode + " message=" + message);
                tvTeamMembers.setText("Members: Unable to load");
            }
        });
    }
}

