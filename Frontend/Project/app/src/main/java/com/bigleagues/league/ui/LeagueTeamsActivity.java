package com.bigleagues.league.ui;

import android.os.Bundle;
import android.util.Log;
import android.widget.TextView;
import android.widget.Toast;
import android.content.Intent;

import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bigleagues.R;
import com.bigleagues.base.BaseAuthenticatedActivity;
import com.bigleagues.league.LeagueService;
import com.bigleagues.league.adapter.LeagueTeamsAdapter;
import com.bigleagues.navigation.BottomNavHelper;
import com.bigleagues.team.TeamService;
import com.bigleagues.team.model.Team;
import com.bigleagues.team.ui.TeamActivity;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public class LeagueTeamsActivity extends BaseAuthenticatedActivity {
    public static final String EXTRA_LEAGUE_ID = "LEAGUE_ID";
    public static final String EXTRA_LEAGUE_NAME = "LEAGUE_NAME";

    private TextView tvTeamsTitle;
    private TextView tvTeamsSubtitle;
    private RecyclerView rvLeagueTeams;
    private LeagueTeamsAdapter teamsAdapter;

    private LeagueService leagueService;
    private TeamService teamService;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_league_teams);

        leagueService = new LeagueService(this);
        teamService = new TeamService(this);

        bindViews();
        setupList();
        BottomNavHelper.setup(this, BottomNavHelper.TAB_NONE);

        long leagueId = getIntent().getLongExtra(EXTRA_LEAGUE_ID, -1);
        String leagueName = getIntent().getStringExtra(EXTRA_LEAGUE_NAME);
        tvTeamsTitle.setText((leagueName != null && !leagueName.trim().isEmpty()) ? leagueName : "League Teams");
        tvTeamsSubtitle.setText("Loading teams...");

        if (leagueId <= 0) {
            Toast.makeText(this, "Missing league ID", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        loadTeamsForLeague(leagueId);
    }

    private void bindViews() {
        tvTeamsTitle = findViewById(R.id.tvTeamsTitle);
        tvTeamsSubtitle = findViewById(R.id.tvTeamsSubtitle);
        rvLeagueTeams = findViewById(R.id.rvLeagueTeams);
    }

    private void setupList() {
        teamsAdapter = new LeagueTeamsAdapter(this::openTeam);
        rvLeagueTeams.setLayoutManager(new LinearLayoutManager(this));
        rvLeagueTeams.setAdapter(teamsAdapter);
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
                        if (fullTeam != null) {
                            enriched.set(index, mergeTeam(team, fullTeam));
                            detailSuccess.incrementAndGet();
                            Log.d("LEAGUE_TEAMS_UI", "Enriched via id teamId=" + teamId);
                        }
                        if (completed.incrementAndGet() == total) {
                            onEnrichmentComplete(enriched, detailSuccess.get());
                        }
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
                        if (fullTeam != null) {
                            enriched.set(index, mergeTeam(team, fullTeam));
                            detailSuccess.incrementAndGet();
                            Log.d("LEAGUE_TEAMS_UI", "Enriched via name teamName=" + teamName);
                        }
                        if (completed.incrementAndGet() == total) {
                            onEnrichmentComplete(enriched, detailSuccess.get());
                        }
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
