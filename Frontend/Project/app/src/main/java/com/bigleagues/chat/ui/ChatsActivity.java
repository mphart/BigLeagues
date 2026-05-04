package com.bigleagues.chat.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.bigleagues.R;
import com.bigleagues.league.LeagueService;
import com.bigleagues.league.model.League;
import com.bigleagues.navigation.BottomNavHelper;
import com.bigleagues.team.TeamService;
import com.bigleagues.team.model.Team;
import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;
import java.util.List;

public class ChatsActivity extends AppCompatActivity {
    private TextView tvLeagueChatsStatus, tvTeamChatsStatus;
    private LinearLayout leagueChatsList, teamChatsList;
    private LeagueService leagueService;
    private TeamService teamService;
    private final List<League> leagues = new ArrayList<>();
    private final List<Team> teams = new ArrayList<>();

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chats);

        leagueService = new LeagueService(this);
        teamService = new TeamService(this);

        bindViews();
        loadChats();
        BottomNavHelper.setup(this, BottomNavHelper.TAB_CHATS);
    }

    private void bindViews() {
        tvLeagueChatsStatus = findViewById(R.id.tvLeagueChatsStatus);
        tvTeamChatsStatus = findViewById(R.id.tvTeamChatsStatus);
        leagueChatsList = findViewById(R.id.leagueChatsList);
        teamChatsList = findViewById(R.id.teamChatsList);
    }

    private void loadChats() {
        tvLeagueChatsStatus.setText("Loading league chats...");
        tvTeamChatsStatus.setText("Loading team chats...");
        loadLeagueChats();
        loadTeamChats();
    }

    private void loadLeagueChats() {
        leagueService.getMyLeagues(new LeagueService.Callback<List<League>>() {
            @Override
            public void onSuccess(List<League> data) {
                leagues.clear();
                if (data != null) {
                    leagues.addAll(data);
                }
                renderLeagueChats();
            }

            @Override
            public void onError(int statusCode, String message) {
                leagues.clear();
                leagueChatsList.removeAllViews();
                tvLeagueChatsStatus.setText(friendlyConnectionMessage(statusCode));
            }
        });
    }

    private void loadTeamChats() {
        teamService.getMyTeams(new TeamService.Callback<List<Team>>() {
            @Override
            public void onSuccess(List<Team> data) {
                teams.clear();
                if (data != null) {
                    teams.addAll(data);
                }
                renderTeamChats();
            }

            @Override
            public void onError(int statusCode, String message) {
                teams.clear();
                teamChatsList.removeAllViews();
                tvTeamChatsStatus.setText(friendlyConnectionMessage(statusCode));
            }
        });
    }

    private void renderLeagueChats() {
        leagueChatsList.removeAllViews();
        if (leagues.isEmpty()) {
            tvLeagueChatsStatus.setText("No league chats yet.");
            return;
        }

        tvLeagueChatsStatus.setText(leagues.size() == 1 ? "1 league chat" : leagues.size() + " league chats");
        for (League league : leagues) {
            leagueChatsList.addView(createChatCard(
                    displayLeagueName(league),
                    leagueSubtitle(league),
                    v -> openLeagueChat(league)
            ));
        }
    }

    private void renderTeamChats() {
        teamChatsList.removeAllViews();
        if (teams.isEmpty()) {
            tvTeamChatsStatus.setText("No team chats yet.");
            return;
        }

        tvTeamChatsStatus.setText(teams.size() == 1 ? "1 team chat" : teams.size() + " team chats");
        for (Team team : teams) {
            teamChatsList.addView(createChatCard(
                    displayTeamName(team),
                    teamSubtitle(team),
                    v -> openTeamChat(team)
            ));
        }
    }

    private MaterialCardView createChatCard(String title, String subtitle, View.OnClickListener listener) {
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

    private void openLeagueChat(@Nullable League league) {
        if (league == null || league.id == null) {
            tvLeagueChatsStatus.setText("League chat data is missing.");
            return;
        }

        Intent intent = new Intent(this, ChatActivity.class);
        intent.putExtra(ChatActivity.EXTRA_CHAT_TYPE, "LEAGUE");
        intent.putExtra(ChatActivity.EXTRA_ROOM_ID, league.id);
        intent.putExtra(ChatActivity.EXTRA_CHAT_NAME, displayLeagueName(league));
        startActivity(intent);
    }

    private void openTeamChat(@Nullable Team team) {
        if (team == null || team.id == null) {
            tvTeamChatsStatus.setText("Team chat data is missing.");
            return;
        }

        Intent intent = new Intent(this, ChatActivity.class);
        intent.putExtra(ChatActivity.EXTRA_CHAT_TYPE, "TEAM");
        intent.putExtra(ChatActivity.EXTRA_ROOM_ID, team.id);
        intent.putExtra(ChatActivity.EXTRA_CHAT_NAME, displayTeamName(team));
        startActivity(intent);
    }

    private String displayLeagueName(League league) {
        return league != null && league.name != null && !league.name.trim().isEmpty()
                ? league.name
                : "League Chat";
    }

    private String leagueSubtitle(League league) {
        if (league == null) {
            return "League details unavailable";
        }

        String sport = league.sport != null && !league.sport.trim().isEmpty() ? league.sport : "Sport unavailable";
        return sport + " - League room #" + league.id;
    }

    private String displayTeamName(Team team) {
        return team != null && team.name != null && !team.name.trim().isEmpty()
                ? team.name
                : "Team Chat";
    }

    private String teamSubtitle(Team team) {
        if (team == null) {
            return "Team details unavailable";
        }

        String sport = team.sport != null && !team.sport.trim().isEmpty() ? team.sport : "Sport unavailable";
        return sport + " - Team room #" + team.id;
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
        return "Can't load chats right now. Please try again.";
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
