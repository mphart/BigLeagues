package com.bigleagues.league.ui;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;
import android.content.Intent;

import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bigleagues.R;
import com.bigleagues.base.BaseAuthenticatedActivity;
import com.bigleagues.data.PermissionBits;
import com.bigleagues.data.SessionManager;
import com.bigleagues.league.LeagueService;
import com.bigleagues.league.adapter.LeagueTeamsAdapter;
import com.bigleagues.navigation.BottomNavHelper;
import com.bigleagues.team.TeamService;
import com.bigleagues.team.model.Team;
import com.bigleagues.team.ui.CreateTeamActivity;
import com.bigleagues.team.ui.TeamActivity;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public class LeagueTeamsActivity extends BaseAuthenticatedActivity {
    public static final String EXTRA_LEAGUE_ID = "LEAGUE_ID";
    public static final String EXTRA_LEAGUE_NAME = "LEAGUE_NAME";
    public static final String EXTRA_LEAGUE_SPORT = "LEAGUE_SPORT";

    private TextView tvTeamsTitle;
    private TextView tvTeamsSubtitle;
    private MaterialButton btnCreateTeam;
    private RecyclerView rvLeagueTeams;
    private LeagueTeamsAdapter teamsAdapter;

    private LeagueService leagueService;
    private TeamService teamService;
    private SessionManager sessionManager;
    private long currentLeagueId = -1;
    private String currentLeagueSport;
    private boolean refreshTeamsOnResume = false;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_league_teams);

        leagueService = new LeagueService(this);
        teamService = new TeamService(this);
        sessionManager = new SessionManager(this);

        bindViews();
        setupList();
        BottomNavHelper.setup(this, BottomNavHelper.TAB_NONE);

        long leagueId = getIntent().getLongExtra(EXTRA_LEAGUE_ID, -1);
        currentLeagueId = leagueId;
        String leagueName = getIntent().getStringExtra(EXTRA_LEAGUE_NAME);
        currentLeagueSport = getIntent().getStringExtra(EXTRA_LEAGUE_SPORT);
        tvTeamsTitle.setText((leagueName != null && !leagueName.trim().isEmpty()) ? leagueName : "League Teams");
        tvTeamsSubtitle.setText("Loading teams...");

        if (leagueId <= 0) {
            Toast.makeText(this, "Missing league ID", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        setupCreateTeamButton(leagueId);
        loadTeamsForLeague(leagueId);
    }

    private void bindViews() {
        tvTeamsTitle = findViewById(R.id.tvTeamsTitle);
        tvTeamsSubtitle = findViewById(R.id.tvTeamsSubtitle);
        btnCreateTeam = findViewById(R.id.btnCreateTeam);
        rvLeagueTeams = findViewById(R.id.rvLeagueTeams);
    }

    private void setupList() {
        teamsAdapter = new LeagueTeamsAdapter(this::openTeam);
        rvLeagueTeams.setLayoutManager(new LinearLayoutManager(this));
        rvLeagueTeams.setAdapter(teamsAdapter);
    }

    private void setupCreateTeamButton(long leagueId) {
        boolean canModifyLeague = sessionManager.hasPermission(PermissionBits.Role.MODIFY_LEAGUE);
        btnCreateTeam.setVisibility(canModifyLeague ? View.VISIBLE : View.GONE);
        btnCreateTeam.setOnClickListener(v -> openCreateTeam(leagueId));
    }

    private void openCreateTeam(long leagueId) {
        if (leagueId <= 0) {
            Toast.makeText(this, "Missing league ID", Toast.LENGTH_SHORT).show();
            return;
        }

        refreshTeamsOnResume = true;
        Intent intent = new Intent(this, CreateTeamActivity.class);
        intent.putExtra(CreateTeamActivity.EXTRA_LEAGUE_ID, leagueId);
        if (currentLeagueSport != null && !currentLeagueSport.trim().isEmpty()) {
            intent.putExtra(CreateTeamActivity.EXTRA_TEAM_SPORT, currentLeagueSport);
        }
        startActivity(intent);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (refreshTeamsOnResume && currentLeagueId > 0) {
            refreshTeamsOnResume = false;
            loadTeamsForLeague(currentLeagueId);
        }
    }

    private void openTeam(Team team) {
        if (team == null) {
            Toast.makeText(this, "Team unavailable", Toast.LENGTH_SHORT).show();
            return;
        }
        if (team.id == null && (team.name == null || team.name.trim().isEmpty())) {
            Toast.makeText(this, "Missing team details", Toast.LENGTH_SHORT).show();
            return;
        }

        Intent intent = new Intent(this, TeamActivity.class);
        if (team.id != null) {
            intent.putExtra(TeamActivity.EXTRA_TEAM_ID, team.id);
        }
        if (team.name != null) {
            intent.putExtra(TeamActivity.EXTRA_TEAM_NAME, team.name);
        }
        startActivity(intent);
    }

    private void loadTeamsForLeague(long leagueId) {
        Log.d("LEAGUE_TEAMS_UI", "Loading teams for leagueId=" + leagueId);
        leagueService.getLeagueTeams(leagueId, new LeagueService.Callback<List<Team>>() {
            @Override
            public void onSuccess(List<Team> teams) {
                Log.d("LEAGUE_TEAMS_UI", "onSuccess teamCount=" + (teams != null ? teams.size() : 0));
                if (teams == null || teams.isEmpty()) {
                    teamsAdapter.submitList(null);
                    tvTeamsSubtitle.setText("No teams in this league yet");
                    return;
                }

                enrichTeams(teams);
            }

            @Override
            public void onError(int statusCode, String message) {
                Log.e("LEAGUE_TEAMS_UI", "onError status=" + statusCode + ", message=" + message);
                tvTeamsSubtitle.setText("Unable to load teams");
                Toast.makeText(LeagueTeamsActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void enrichTeams(List<Team> teams) {
        List<Team> enriched = new ArrayList<>(teams);
        AtomicInteger completed = new AtomicInteger(0);
        int total = teams.size();
        AtomicInteger detailSuccess = new AtomicInteger(0);

        for (int i = 0; i < teams.size(); i++) {
            final int index = i;
            Team team = teams.get(i);
            if (team == null) {
                if (completed.incrementAndGet() == total) {
                    onEnrichmentComplete(enriched, detailSuccess.get());
                }
                continue;
            }

            if (team.id != null) {
                long teamId = team.id;
                teamService.getTeam(teamId, new TeamService.Callback<Team>() {
                    @Override
                    public void onSuccess(Team fullTeam) {
                        Team merged = fullTeam != null ? mergeTeam(team, fullTeam) : team;
                        loadMembersForTeam(merged, index, enriched, completed, total, detailSuccess, "id", String.valueOf(teamId));
                    }

                    @Override
                    public void onError(int statusCode, String message) {
                        Log.w("LEAGUE_TEAMS_UI", "Enrich by id failed teamId=" + teamId + " status=" + statusCode + " message=" + message);
                        if (completed.incrementAndGet() == total) {
                            onEnrichmentComplete(enriched, detailSuccess.get());
                        }
                    }
                });
                continue;
            }

            if (team.name != null && !team.name.trim().isEmpty()) {
                String teamName = team.name.trim();
                teamService.getTeamByName(teamName, new TeamService.Callback<Team>() {
                    @Override
                    public void onSuccess(Team fullTeam) {
                        Team merged = fullTeam != null ? mergeTeam(team, fullTeam) : team;
                        loadMembersForTeam(merged, index, enriched, completed, total, detailSuccess, "name", teamName);
                    }

                    @Override
                    public void onError(int statusCode, String message) {
                        Log.w("LEAGUE_TEAMS_UI", "Enrich by name failed teamName=" + teamName + " status=" + statusCode + " message=" + message);
                        if (completed.incrementAndGet() == total) {
                            onEnrichmentComplete(enriched, detailSuccess.get());
                        }
                    }
                });
                continue;
            }

            if (completed.incrementAndGet() == total) {
                onEnrichmentComplete(enriched, detailSuccess.get());
            }
        }
    }

    private void loadMembersForTeam(
            Team baseTeam,
            int index,
            List<Team> enriched,
            AtomicInteger completed,
            int total,
            AtomicInteger detailSuccess,
            String via,
            String key
    ) {
        if (baseTeam == null || baseTeam.id == null) {
            enriched.set(index, baseTeam);
            if (baseTeam != null) {
                detailSuccess.incrementAndGet();
            }
            Log.d("LEAGUE_TEAMS_UI", "Enriched via " + via + " " + key + " (no team id for members endpoint)");
            if (completed.incrementAndGet() == total) {
                onEnrichmentComplete(enriched, detailSuccess.get());
            }
            return;
        }

        long teamId = baseTeam.id;
        teamService.getTeamMembers(teamId, new TeamService.Callback<List<com.bigleagues.league.model.User>>() {
            @Override
            public void onSuccess(List<com.bigleagues.league.model.User> users) {
                baseTeam.members = users;
                enriched.set(index, baseTeam);
                detailSuccess.incrementAndGet();
                Log.d("LEAGUE_TEAMS_UI", "Enriched via " + via + " " + key + " with members count=" + (users != null ? users.size() : 0));
                if (completed.incrementAndGet() == total) {
                    onEnrichmentComplete(enriched, detailSuccess.get());
                }
            }

            @Override
            public void onError(int statusCode, String message) {
                enriched.set(index, baseTeam);
                detailSuccess.incrementAndGet();
                Log.w("LEAGUE_TEAMS_UI", "Members fetch failed teamId=" + teamId + " status=" + statusCode + " message=" + message);
                if (completed.incrementAndGet() == total) {
                    onEnrichmentComplete(enriched, detailSuccess.get());
                }
            }
        });
    }

    private Team mergeTeam(Team base, Team detailed) {
        Team merged = new Team(
                detailed.id != null ? detailed.id : base.id,
                detailed.name != null ? detailed.name : base.name,
                detailed.sport != null ? detailed.sport : base.sport,
                detailed.leagueId != null ? detailed.leagueId : base.leagueId
        );
        merged.members = detailed.members != null ? detailed.members : base.members;
        return merged;
    }

    private void onEnrichmentComplete(List<Team> teams, int detailSuccessCount) {
        teamsAdapter.submitList(teams);
        tvTeamsSubtitle.setText(teams.size() + " team(s)");
        Log.d("LEAGUE_TEAMS_UI", "Enrichment complete: teams=" + teams.size() + ", detailSuccess=" + detailSuccessCount);
    }
}
