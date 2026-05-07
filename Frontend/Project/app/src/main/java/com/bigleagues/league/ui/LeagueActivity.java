package com.bigleagues.league.ui;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import com.bigleagues.base.BaseAuthenticatedActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bigleagues.HomeActivity;
import com.bigleagues.R;
import com.bigleagues.chat.ui.ChatActivity;
import com.bigleagues.data.PermissionBits;
import com.bigleagues.data.SessionManager;
import com.bigleagues.game.api.GameService;
import com.bigleagues.game.model.Game;
import com.bigleagues.game.ui.GameInfoActivity;
import com.bigleagues.game.ui.GamesActivity;
import com.bigleagues.game.ui.SubmitStatsActivity;
import com.bigleagues.game.ui.ViewStatsActivity;
import com.bigleagues.league.LeagueService;
import com.bigleagues.league.RuleService;
import com.bigleagues.league.adapter.RulesPreviewAdapter;
import com.bigleagues.league.model.League;
import com.bigleagues.league.model.LeagueRule;
import com.bigleagues.navigation.BottomNavHelper;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

/**
 * Activity for displaying the details of a specific league.
 * It shows information like league name, sport, location, commissioner, and a preview of rules.
 * Users can access league chat, edit or delete the league (if permitted), and view teams/games.
 */
public class LeagueActivity extends BaseAuthenticatedActivity {
    private TextView tvLeagueName, tvSportTitle, tvLeagueMeta, tvLeagueStatus, tvRulesSummary, tvGameMatchup, tvGameDetails;
    private MaterialButton btnLeagueChat, btnViewTeams, btnViewRules, btnSeeAllRules, btnViewGame, btnJoinLeague;
    private RecyclerView rvRulesPreview;
    private RulesPreviewAdapter rulesAdapter;
    private Button btnDelete, btnEdit;
    private LeagueService service;
    private RuleService ruleService;
    private GameService gameService;
    private SessionManager sessionManager;
    private List<String> leagueRules = new ArrayList<>();
    private boolean joinedLeagueInSession = false;
    private Long currentLeagueId;
    private Game featuredGame;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_league);

        service = new LeagueService(this);
        ruleService = new RuleService(this);
        gameService = new GameService(this);
        sessionManager = new SessionManager(this);

        bindViews();
        setupRulesPreview();
        BottomNavHelper.setup(this, BottomNavHelper.TAB_NONE);

        Long leagueId = getIntent().getLongExtra("LEAGUE_ID", -1);
        currentLeagueId = leagueId;

        if (leagueId == -1) {
            Log.e("LEAGUE", "No league ID passed!");
            finish();
            return;
        }

        // Fetch league data from the server
        service.getLeague(leagueId, new LeagueService.Callback<League>() {
            @Override
            public void onSuccess(League league) {
                if (league == null) {
                    Toast.makeText(LeagueActivity.this, "Failed to load league data", Toast.LENGTH_LONG).show();
                    finish();
                    return;
                }
                Log.d("LEAGUE", "Loaded league: " + league.name);
                renderLeague(league);
                setupClickListeners(league);
            }

            @Override
            public void onError(int statusCode, String message) {
                Log.e("LEAGUE", "Error " + statusCode + ": " + message);
                Toast.makeText(LeagueActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    /**
     * Binds UI components from the layout to class variables.
     */
    private void bindViews() {
        tvLeagueName = findViewById(R.id.tvLeagueName);
        tvSportTitle = findViewById(R.id.tvSportTitle);
        tvLeagueMeta = findViewById(R.id.tvLeagueMeta);
        tvLeagueStatus = findViewById(R.id.tvLeagueStatus);

        btnLeagueChat = findViewById(R.id.btnLeagueChat);
        btnViewTeams = findViewById(R.id.btnViewMembers);
        btnViewRules = findViewById(R.id.btnViewRules);
        btnViewGame = findViewById(R.id.btnGameDetails);
        btnJoinLeague = findViewById(R.id.btnJoinLeague);
        btnDelete = findViewById(R.id.btn_league_delete);
        btnEdit = findViewById(R.id.btn_league_edit);
        tvGameMatchup = findViewById(R.id.tvGameMatchup);
        tvGameDetails = findViewById(R.id.tvGameDetails);

        rvRulesPreview = findViewById(R.id.rvRulesPreview);
        btnSeeAllRules = findViewById(R.id.btnSeeAllRules);
        tvRulesSummary = findViewById(R.id.tvRulesSummary);
    }

    /**
     * Initializes the RecyclerView for showing a preview of league rules.
     */
    private void setupRulesPreview() {
        rulesAdapter = new RulesPreviewAdapter(rule -> {
            // Optional: open rule detail screen or expand/collapse
        });

        rvRulesPreview.setLayoutManager(new LinearLayoutManager(this));
        rvRulesPreview.setAdapter(rulesAdapter);
        rvRulesPreview.setNestedScrollingEnabled(false);
    }

    /**
     * Populates the UI with data from the fetched {@link League} object.
     * @param league The league data to display.
     */
    private void renderLeague(League league) {
        tvLeagueName.setText(league.name != null ? league.name : "League");
        tvSportTitle.setText(league.sport != null ? league.sport : "Sport");

        String meta = "Location: " + league.state
                + " - " + league.zipcode;
        tvLeagueMeta.setText(meta);

        String commissionerName = "N/A";
        if (league.commissioner != null && league.commissioner.username != null) {
            commissionerName = league.commissioner.username;
        } else if (league.getCommissionerId() != null) {
            commissionerName = "User #" + league.getCommissionerId();
        }

        String commissionerText = "Commissioner : " + commissionerName;
        tvLeagueStatus.setText(commissionerText);

        joinedLeagueInSession = isKnownLeagueMember(league);
        updateJoinButtonState(joinedLeagueInSession);

        loadLeagueRules(league.id);
        loadFeaturedGame(league.id);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (currentLeagueId != null && currentLeagueId != -1) {
            loadLeagueRules(currentLeagueId);
            loadFeaturedGame(currentLeagueId);
        }
    }

    /**
     * Creates a subset of the league rules for the preview section.
     * @param league The league containing rules.
     * @param maxCount Maximum number of rules to include in the preview.
     * @return A list of rule text for preview.
     */
    private List<String> buildRulesPreview(List<String> all, int maxCount) {
        if (all == null || all.isEmpty()) {
            return new ArrayList<>();
        }
        int end = Math.min(maxCount, all.size());
        return new ArrayList<>(all.subList(0, end));
    }

    private void loadLeagueRules(Long leagueId) {
        if (leagueId == null) {
            updateRulesPreview(new ArrayList<>());
            return;
        }

        ruleService.getLeagueRules(leagueId, new RuleService.Callback<List<LeagueRule>>() {
            @Override
            public void onSuccess(List<LeagueRule> data) {
                List<String> rules = new ArrayList<>();
                for (LeagueRule rule : data) {
                    if (rule != null && rule.rule != null && !rule.rule.isEmpty()) {
                        rules.add(rule.rule);
                    }
                }
                updateRulesPreview(rules);
            }

            @Override
            public void onError(int statusCode, String message) {
                Log.e("RULES", "Failed to load rules: " + statusCode + " " + message);
                updateRulesPreview(new ArrayList<>());
                Toast.makeText(LeagueActivity.this, "Unable to load rules", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void updateRulesPreview(List<String> rules) {
        leagueRules = rules != null ? rules : new ArrayList<>();
        List<String> preview = buildRulesPreview(leagueRules, 3);
        rulesAdapter.submitList(preview);

        boolean hasRules = !leagueRules.isEmpty();
        String summary = hasRules ? (leagueRules.size() + " rule" + (leagueRules.size() == 1 ? "" : "s") + " defined")
                : "No rules have been added yet";
        tvRulesSummary.setText(summary);

        rvRulesPreview.setAlpha(hasRules ? 1f : 0.6f);
        btnSeeAllRules.setEnabled(hasRules);
    }

    private void loadFeaturedGame(Long leagueId) {
        if (leagueId == null || leagueId <= 0) {
            renderNoFeaturedGame();
            return;
        }

        tvGameMatchup.setText("Loading games...");
        tvGameDetails.setText("");
        btnViewGame.setEnabled(false);

        gameService.getGameArray(leagueId, new GameService.Callback<List<Game>>() {
            @Override
            public void onSuccess(List<Game> data) {
                if (data == null || data.isEmpty()) {
                    renderNoFeaturedGame();
                    return;
                }

                featuredGame = chooseFeaturedGame(data);
                renderFeaturedGame(featuredGame);
            }

            @Override
            public void onError(int statusCode, String message) {
                Log.e("LEAGUE_GAMES", "Failed to load games: " + statusCode + " " + message);
                renderNoFeaturedGame();
            }
        });
    }

    private Game chooseFeaturedGame(List<Game> games) {
        for (Game game : games) {
            if (game != null && "IN_PROGRESS".equalsIgnoreCase(game.status)) {
                return game;
            }
        }
        for (Game game : games) {
            if (game != null && "SCHEDULED".equalsIgnoreCase(game.status)) {
                return game;
            }
        }
        return games.get(0);
    }

    private void renderFeaturedGame(Game game) {
        if (game == null) {
            renderNoFeaturedGame();
            return;
        }

        tvGameMatchup.setText("Team #" + game.team1ID + " vs Team #" + game.team2ID);
        tvGameDetails.setText(buildGameDetails(game));
        btnViewGame.setText("View Game");
        btnViewGame.setEnabled(true);
    }

    private String buildGameDetails(Game game) {
        String status = game.status != null && !game.status.isEmpty() ? game.status : "Status unavailable";
        String location = game.location != null && !game.location.isEmpty() ? game.location : "Location unavailable";

        String dateTime = "";
        if (game.date != null && !game.date.isEmpty()) {
            dateTime = game.date;
        }
        if (game.time != null && !game.time.isEmpty()) {
            dateTime = dateTime.isEmpty() ? game.time : dateTime + " " + game.time;
        }

        if (dateTime.isEmpty()) {
            return status + " - " + location;
        }
        return status + " - " + dateTime + " - " + location;
    }

    private void renderNoFeaturedGame() {
        featuredGame = null;
        tvGameMatchup.setText("No games scheduled");
        tvGameDetails.setText("Create or view games for this league.");
        btnViewGame.setText("View Games");
        btnViewGame.setEnabled(currentLeagueId != null && currentLeagueId > 0);
    }

    /**
     * Sets up click listeners for various buttons in the activity.
     * @param league The league object context for the actions.
     */
    private void setupClickListeners(@Nullable League league) {
        btnLeagueChat.setOnClickListener(v -> handleOpenLeagueChat(league));

        btnViewTeams.setOnClickListener(v -> openTeams(league));

        btnViewGame.setOnClickListener(v -> openFeaturedGameOrList(league));

        btnJoinLeague.setOnClickListener(v -> joinLeague(league));

        btnEdit.setVisibility(sessionManager.hasPermission(PermissionBits.Role.MODIFY_LEAGUE) ? View.VISIBLE : View.GONE);
        btnDelete.setVisibility(sessionManager.hasPermission(PermissionBits.Role.DELETE_UNOWNED_LEAGUE) ? View.VISIBLE : View.GONE);

        btnEdit.setOnClickListener(v -> {
            Intent intent = new Intent(LeagueActivity.this, EditLeagueActivity.class);
            intent.putExtra("LEAGUE_ID", league.id);
            startActivity(intent);
        });

        btnDelete.setOnClickListener(v -> {
            new AlertDialog.Builder(this)
                    .setTitle("Delete League")
                    .setMessage("Are you sure you want to delete this league?")
                    .setPositiveButton("Delete", (dialog, which) -> {

                        service.deleteLeague(league.id, new LeagueService.Callback<League>() {
                            @Override
                            public void onSuccess(League data) {
                                Toast.makeText(LeagueActivity.this, "League deleted", Toast.LENGTH_SHORT).show();
                                startActivity(new Intent(LeagueActivity.this, HomeActivity.class));
                            }

                            @Override
                            public void onError(int statusCode, String message) {
                                Toast.makeText(LeagueActivity.this, message, Toast.LENGTH_LONG).show();
                            }
                        });

                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });

        btnViewRules.setOnClickListener(v -> openRules(league));
        btnSeeAllRules.setOnClickListener(v -> openRules(league));
    }

    /**
     * Navigates to the rules screen or shows a message if not implemented.
     * @param league The league context.
     */
    private void openRules(@Nullable League league) {
        if (league == null || league.id == null) {
            Toast.makeText(this, "League data unavailable", Toast.LENGTH_SHORT).show();
            return;
        }

        Intent intent = new Intent(this, LeagueRulesActivity.class);
        intent.putExtra(LeagueRulesActivity.EXTRA_LEAGUE_ID, league.id);
        intent.putExtra(LeagueRulesActivity.EXTRA_LEAGUE_NAME, league.name);
        startActivity(intent);
    }

    private void openTeams(@Nullable League league) {
        if (league == null || league.id == null) {
            Toast.makeText(this, "League data unavailable", Toast.LENGTH_SHORT).show();
            return;
        }

        Intent intent = new Intent(this, LeagueTeamsActivity.class);
        intent.putExtra(LeagueTeamsActivity.EXTRA_LEAGUE_ID, league.id);
        intent.putExtra(LeagueTeamsActivity.EXTRA_LEAGUE_NAME, league.name);
        intent.putExtra(LeagueTeamsActivity.EXTRA_LEAGUE_SPORT, league.sport);
        startActivity(intent);
    }

    private void openFeaturedGameOrList(@Nullable League league) {
        if (featuredGame == null) {
            openGamesList(league);
            return;
        }

        Intent intent;
        if ("IN_PROGRESS".equalsIgnoreCase(featuredGame.status)) {
            intent = new Intent(this, SubmitStatsActivity.class);
        } else if ("COMPLETED".equalsIgnoreCase(featuredGame.status)) {
            intent = new Intent(this, ViewStatsActivity.class);
        } else {
            intent = new Intent(this, GameInfoActivity.class);
        }
        intent.putExtra("GAME_ID", featuredGame.id);
        intent.putExtra("LEAGUE_ID", featuredGame.leagueID);
        startActivity(intent);
    }

    private void openGamesList(@Nullable League league) {
        Long leagueId = league != null ? league.id : currentLeagueId;
        if (leagueId == null || leagueId <= 0) {
            Toast.makeText(this, "League data unavailable", Toast.LENGTH_SHORT).show();
            return;
        }

        Intent intent = new Intent(this, GamesActivity.class);
        intent.putExtra("LEAGUE_ID", leagueId);
        startActivity(intent);
    }

    private void joinLeague(@Nullable League league) {
        if (league == null || league.id == null) {
            Toast.makeText(getApplicationContext(), "League ID is missing", Toast.LENGTH_SHORT).show();
            return;
        }

        if (isKnownLeagueMember(league)) {
            joinedLeagueInSession = true;
            updateJoinButtonState(true);
            Toast.makeText(getApplicationContext(), "You are already a league member", Toast.LENGTH_SHORT).show();
            return;
        }

        long userId = sessionManager.getUserId();
        if (userId < 0) {
            Toast.makeText(getApplicationContext(), "Please sign in to join leagues", Toast.LENGTH_SHORT).show();
            return;
        }

        btnJoinLeague.setEnabled(false);
        btnJoinLeague.setText("Joining...");

        Long memberPermission = PermissionBits.requires(PermissionBits.Role.JOIN_LEAGUE);
        service.addLeagueMember(league.id, userId, memberPermission, new LeagueService.Callback<Void>() {
            @Override
            public void onSuccess(Void data) {
                joinedLeagueInSession = true;
                updateJoinButtonState(true);
                Toast.makeText(LeagueActivity.this, "Joined league chat access granted", Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onError(int statusCode, String message) {
                Log.e("LEAGUE_JOIN", "Join failed: " + statusCode + " " + message);
                String normalized = message != null ? message.toLowerCase() : "";
                if (statusCode == 409 || normalized.contains("already")) {
                    joinedLeagueInSession = true;
                    updateJoinButtonState(true);
                    Toast.makeText(LeagueActivity.this, "You are already a league member", Toast.LENGTH_SHORT).show();
                    return;
                }

                btnJoinLeague.setEnabled(true);
                btnJoinLeague.setText("Join League");
                Toast.makeText(LeagueActivity.this, friendlyJoinError(statusCode, message), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void handleOpenLeagueChat(@Nullable League league) {
        if (league == null || league.id == null) {
            Toast.makeText(getApplicationContext(), "League ID is missing", Toast.LENGTH_SHORT).show();
            return;
        }

        if (joinedLeagueInSession || "Joined".contentEquals(btnJoinLeague.getText())) {
            openLeagueChat(league);
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("League Chat Access")
                .setMessage("If you're not a league member, chat will close as unauthorized. Join league now to enable chat?")
                .setPositiveButton("Join and Chat", (dialog, which) -> joinLeagueThenOpenChat(league))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void joinLeagueThenOpenChat(League league) {
        long userId = sessionManager.getUserId();
        if (userId < 0) {
            Toast.makeText(getApplicationContext(), "Please sign in to join leagues", Toast.LENGTH_SHORT).show();
            return;
        }

        Long memberPermission = PermissionBits.requires(PermissionBits.Role.JOIN_LEAGUE);
        service.addLeagueMember(league.id, userId, memberPermission, new LeagueService.Callback<Void>() {
            @Override
            public void onSuccess(Void data) {
                joinedLeagueInSession = true;
                updateJoinButtonState(true);
                openLeagueChat(league);
            }

            @Override
            public void onError(int statusCode, String message) {
                Log.e("LEAGUE_JOIN", "Join-and-chat failed: " + statusCode + " " + message);
                String normalized = message != null ? message.toLowerCase() : "";
                if (statusCode == 409 || normalized.contains("already")) {
                    joinedLeagueInSession = true;
                    updateJoinButtonState(true);
                    openLeagueChat(league);
                    return;
                }

                Toast.makeText(LeagueActivity.this, friendlyJoinError(statusCode, message), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void openLeagueChat(League league) {
        Intent intent = new Intent(this, ChatActivity.class);
        intent.putExtra(ChatActivity.EXTRA_CHAT_TYPE, "LEAGUE");
        intent.putExtra(ChatActivity.EXTRA_ROOM_ID, league.id);
        intent.putExtra(ChatActivity.EXTRA_CHAT_NAME, league.name);
        startActivity(intent);
    }

    private String friendlyJoinError(int statusCode, String message) {
        if (statusCode == 401) {
            return "Your session expired. Please sign in again.";
        }
        if (statusCode == 403) {
            return "You do not have permission to join this league.";
        }
        if (statusCode == 404) {
            return "League or user was not found.";
        }
        if (statusCode == 400 || statusCode == -1) {
            return "Unable to join right now. Please try again.";
        }

        if (message != null && !message.trim().isEmpty() && !"Unknown error".equalsIgnoreCase(message.trim())) {
            return message;
        }
        return "Join failed (HTTP " + statusCode + ").";
    }

    private void updateJoinButtonState(boolean isJoined) {
        btnJoinLeague.setEnabled(!isJoined);
        btnJoinLeague.setText(isJoined ? "Joined" : "Join League");
    }

    private boolean isKnownLeagueMember(@Nullable League league) {
        if (league == null || league.id == null) {
            return false;
        }

        long userId = sessionManager.getUserId();
        if (userId < 0) {
            return false;
        }

        if (joinedLeagueInSession) {
            return true;
        }

        return false;
    }
}


