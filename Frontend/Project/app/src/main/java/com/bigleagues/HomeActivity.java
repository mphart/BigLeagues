package com.bigleagues;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.bigleagues.game.ui.GamesActivity;
import com.bigleagues.data.PermissionBits;
import com.bigleagues.data.SessionManager;
import com.bigleagues.league.LeagueService;
import com.bigleagues.league.model.League;
import com.bigleagues.league.ui.CreateLeagueActivity;
import com.bigleagues.league.ui.DiscoverLeaguesActivity;
import com.bigleagues.league.ui.LeagueActivity;
import com.bigleagues.navigation.BottomNavHelper;
import com.bigleagues.team.TeamService;
import com.bigleagues.team.model.Team;
import com.bigleagues.team.ui.TeamActivity;
import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;
import java.util.List;

public class HomeActivity extends AppCompatActivity {
    private TextView tvWelcome, tvLeagueStatus, tvTeamStatus, tvGamesStatus;
    private LinearLayout discoverList, leagueList, teamList, quickActionsList;
    private LeagueService leagueService;
    private TeamService teamService;
    private SessionManager sessionManager;
    private final List<League> myLeagues = new ArrayList<>();
    private final List<Team> myTeams = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        leagueService = new LeagueService(this);
        teamService = new TeamService(this);
        sessionManager = new SessionManager(this);

        bindViews();
        setupContent();
        setupQuickActions();
        loadHomeData();
        BottomNavHelper.setup(this, BottomNavHelper.TAB_HOME);
    }

    private void bindViews() {
        tvWelcome = findViewById(R.id.tvWelcome);
        tvLeagueStatus = findViewById(R.id.tvLeagueStatus);
        tvTeamStatus = findViewById(R.id.tvTeamStatus);
        tvGamesStatus = findViewById(R.id.tvGamesStatus);
        discoverList = findViewById(R.id.discoverList);
        leagueList = findViewById(R.id.leagueList);
        teamList = findViewById(R.id.teamList);
        quickActionsList = findViewById(R.id.quickActionsList);
    }

    private void setupContent() {
        tvWelcome.setText("Welcome to Big Leagues");
        tvLeagueStatus.setText("Loading your leagues...");
        tvTeamStatus.setText("Loading your teams...");
        tvGamesStatus.setText("Games open from your first league once your leagues load.");
        setupDiscover();
    }

    private void setupDiscover() {
        discoverList.removeAllViews();
        discoverList.addView(createCard(
                "Search for Leagues",
                "Find leagues by sport, state, or zipcode",
                v -> startActivity(new Intent(this, DiscoverLeaguesActivity.class))
        ));
    }

    private void setupQuickActions() {
        quickActionsList.removeAllViews();
        if (sessionManager.hasPermission(PermissionBits.Role.CREATE_LEAGUE)) {
            quickActionsList.addView(createCard(
                    "Create League",
                    "Start a new league and invite teams",
                    v -> startActivity(new Intent(this, CreateLeagueActivity.class))
            ));
        }
        quickActionsList.addView(createCard(
                "Games",
                "Open the schedule for your first league",
                v -> openGamesForFirstLeague()
        ));
    }

    private void loadHomeData() {
        loadLeagues();
        loadTeams();
    }

    private void loadLeagues() {
        leagueService.getMyLeagues(new LeagueService.Callback<List<League>>() {
            @Override
            public void onSuccess(List<League> leagues) {
                myLeagues.clear();
                if (leagues != null) {
                    myLeagues.addAll(leagues);
                }
                renderLeagues();
            }

            @Override
            public void onError(int statusCode, String message) {
                myLeagues.clear();
                leagueList.removeAllViews();
                tvLeagueStatus.setText(friendlyConnectionMessage(statusCode));
                tvGamesStatus.setText("Can't load games because leagues are unavailable.");
            }
        });
    }

    private void loadTeams() {
        teamService.getMyTeams(new TeamService.Callback<List<Team>>() {
            @Override
            public void onSuccess(List<Team> teams) {
                myTeams.clear();
                if (teams != null) {
                    myTeams.addAll(teams);
                }
                renderTeams();
            }

            @Override
            public void onError(int statusCode, String message) {
                myTeams.clear();
                teamList.removeAllViews();
                tvTeamStatus.setText(friendlyConnectionMessage(statusCode));
            }
        });
    }

    private void renderLeagues() {
        leagueList.removeAllViews();
        if (myLeagues.isEmpty()) {
            tvLeagueStatus.setText("You are not in any leagues yet.");
            tvGamesStatus.setText("Create or join a league to see games here.");
            return;
        }

        tvLeagueStatus.setText(myLeagues.size() == 1 ? "1 league found" : myLeagues.size() + " leagues found");
        tvGamesStatus.setText("Open games for " + displayLeagueName(myLeagues.get(0)));
        for (League league : myLeagues) {
            leagueList.addView(createCard(
                    displayLeagueName(league),
                    leagueSubtitle(league),
                    v -> openLeague(league)
            ));
        }
    }

    private void renderTeams() {
        teamList.removeAllViews();
        if (myTeams.isEmpty()) {
            tvTeamStatus.setText("You are not on any teams yet.");
            return;
        }

        tvTeamStatus.setText(myTeams.size() == 1 ? "1 team found" : myTeams.size() + " teams found");
        for (Team team : myTeams) {
            teamList.addView(createCard(
                    displayTeamName(team),
                    teamSubtitle(team),
                    v -> openTeam(team)
            ));
        }
    }

    private MaterialCardView createCard(String title, String subtitle, View.OnClickListener listener) {
        MaterialCardView card = new MaterialCardView(this);
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        cardParams.topMargin = dp(10);
        card.setLayoutParams(cardParams);
        card.setRadius(dp(8));
        card.setCardElevation(dp(2));
        card.setStrokeWidth(dp(1));
        card.setClickable(true);
        card.setFocusable(true);
        card.setOnClickListener(listener);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(16), dp(16), dp(16));

        TextView tvTitle = new TextView(this);
        tvTitle.setText(title);
        tvTitle.setTextSize(18);
        tvTitle.setTextColor(getColorFromAttr(com.google.android.material.R.attr.colorOnSurface));
        tvTitle.setTypeface(tvTitle.getTypeface(), android.graphics.Typeface.BOLD);
        content.addView(tvTitle);

        TextView tvSubtitle = new TextView(this);
        tvSubtitle.setText(subtitle);
        tvSubtitle.setTextSize(14);
        tvSubtitle.setTextColor(getColorFromAttr(com.google.android.material.R.attr.colorOnSurfaceVariant));
        LinearLayout.LayoutParams subtitleParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        subtitleParams.topMargin = dp(6);
        tvSubtitle.setLayoutParams(subtitleParams);
        content.addView(tvSubtitle);

        card.addView(content);
        return card;
    }

    private void openLeague(@Nullable League league) {
        if (league == null || league.id == null) {
            tvLeagueStatus.setText("League data is missing. Please refresh and try again.");
            return;
        }

        Intent intent = new Intent(this, LeagueActivity.class);
        intent.putExtra("LEAGUE_ID", league.id);
        startActivity(intent);
    }

    private void openTeam(@Nullable Team team) {
        if (team == null || team.id == null) {
            tvTeamStatus.setText("Team data is missing. Please refresh and try again.");
            return;
        }

        Intent intent = new Intent(this, TeamActivity.class);
        intent.putExtra(TeamActivity.EXTRA_TEAM_ID, team.id);
        intent.putExtra(TeamActivity.EXTRA_TEAM_NAME, team.name);
        startActivity(intent);
    }

    private void openGamesForFirstLeague() {
        if (myLeagues.isEmpty() || myLeagues.get(0).id == null) {
            tvGamesStatus.setText("No league is available for games yet.");
            return;
        }

        Intent intent = new Intent(this, GamesActivity.class);
        intent.putExtra("LEAGUE_ID", myLeagues.get(0).id);
        startActivity(intent);
    }

    private String displayLeagueName(League league) {
        return league != null && league.name != null && !league.name.trim().isEmpty()
                ? league.name
                : "League";
    }

    private String leagueSubtitle(League league) {
        if (league == null) {
            return "League details unavailable";
        }

        String sport = league.sport != null && !league.sport.trim().isEmpty() ? league.sport : "Sport unavailable";
        String state = league.state != null && !league.state.trim().isEmpty() ? league.state : "Location unavailable";
        return sport + " - " + state + " " + league.zipcode;
    }

    private String displayTeamName(Team team) {
        return team != null && team.name != null && !team.name.trim().isEmpty()
                ? team.name
                : "Team";
    }

    private String teamSubtitle(Team team) {
        if (team == null) {
            return "Team details unavailable";
        }

        String sport = team.sport != null && !team.sport.trim().isEmpty() ? team.sport : "Sport unavailable";
        String league = team.leagueId != null ? "League #" + team.leagueId : "League unavailable";
        return sport + " - " + league;
    }

    private String friendlyConnectionMessage(int statusCode) {
        if (statusCode == -1) {
            return "Can't connect to Big Leagues. Check your connection and try again.";
        }
        if (statusCode == 401) {
            return "Your session expired. Please sign in again.";
        }
        if (statusCode == 403) {
            return "You do not have permission to view this yet.";
        }
        return "Can't load this right now. Please try again.";
    }

    private int getColorFromAttr(int attr) {
        android.util.TypedValue value = new android.util.TypedValue();
        getTheme().resolveAttribute(attr, value, true);
        return value.data;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }
}
