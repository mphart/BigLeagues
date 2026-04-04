package com.bigleagues.league.ui;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bigleagues.HomeActivity;
import com.bigleagues.R;
import com.bigleagues.auth.LoginActivity;
import com.bigleagues.chat.ui.ChatActivity;
import com.bigleagues.data.SessionManager;
import com.bigleagues.league.LeagueService;
import com.bigleagues.league.model.League;
import com.bigleagues.league.model.LeagueRuleText;
import com.bigleagues.league.adapter.RulesPreviewAdapter;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

/**
 * Activity for displaying the details of a specific league.
 * It shows information like league name, sport, location, commissioner, and a preview of rules.
 * Users can access league chat, edit or delete the league (if permitted), and view members/games.
 */
public class LeagueActivity extends AppCompatActivity {
    private TextView tvLeagueName, tvSportTitle, tvLeagueMeta, tvLeagueStatus;
    private MaterialButton btnLeagueChat, btnViewMembers, btnViewRules, btnSeeAllRules, btnViewGame;
    private RecyclerView rvRulesPreview;
    private RulesPreviewAdapter rulesAdapter;
    private Button btnDelete, btnEdit;
    private SessionManager sessionManager;
    private LeagueService service;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_league);

        sessionManager = new SessionManager(this);
        service = new LeagueService(this);

        bindViews();
        setupRulesPreview();

        Long leagueId = getIntent().getLongExtra("LEAGUE_ID", -1);

        if (leagueId == -1) {
            Log.e("LEAGUE", "No league ID passed!");
            finish();
            return;
        }

        // Fetch league data from the server
        service.getLeague(leagueId, new LeagueService.Callback<League>() {
            @Override
            public void onSuccess(League league) {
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
        btnViewMembers = findViewById(R.id.btnViewMembers);
        btnViewRules = findViewById(R.id.btnViewRules);
        btnViewGame = findViewById(R.id.btnGameDetails);
        btnDelete = findViewById(R.id.btn_league_delete);
        btnEdit = findViewById(R.id.btn_league_edit);

        rvRulesPreview = findViewById(R.id.rvRulesPreview);
        btnSeeAllRules = findViewById(R.id.btnSeeAllRules);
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
                + " • " + league.zipcode;
        tvLeagueMeta.setText(meta);

        String commissionerText = "Commissioner : " + (league.commissioner.username != null ? league.commissioner.username : "N/A");
        tvLeagueStatus.setText(commissionerText);

        // Rules preview list (top 3)
        List<LeagueRuleText> preview = buildRulesPreview(league, 3);
        rulesAdapter.submitList(preview);

        boolean hasRules = league.rules != null
                && league.rules.ruleBook != null
                && !league.rules.ruleBook.isEmpty();

        rvRulesPreview.setAlpha(hasRules ? 1f : 0.6f);
        btnSeeAllRules.setEnabled(hasRules);
        btnViewRules.setEnabled(hasRules);
    }

    /**
     * Creates a subset of the league rules for the preview section.
     * @param league The league containing rules.
     * @param maxCount Maximum number of rules to include in the preview.
     * @return A list of rules for preview.
     */
    private List<LeagueRuleText> buildRulesPreview(League league, int maxCount) {
        if (league == null || league.rules == null || league.rules.ruleBook == null) {
            return new ArrayList<>();
        }
        List<LeagueRuleText> all = league.rules.ruleBook;
        int end = Math.min(maxCount, all.size());
        return new ArrayList<>(all.subList(0, end));
    }

    /**
     * Sets up click listeners for various buttons in the activity.
     * @param league The league object context for the actions.
     */
    private void setupClickListeners(@Nullable League league) {
        btnLeagueChat.setOnClickListener(v -> {
            Intent intent = new Intent(this, ChatActivity.class);
            intent.putExtra(ChatActivity.EXTRA_CHAT_TYPE, "LEAGUE");
            intent.putExtra(ChatActivity.EXTRA_ROOM_ID, league.id);
            intent.putExtra(ChatActivity.EXTRA_USERNAME, sessionManager.getUsername());
            intent.putExtra(ChatActivity.EXTRA_CHAT_NAME, league.name);
            startActivity(intent);
        });

        btnViewMembers.setOnClickListener(v -> {
            Toast.makeText(getApplicationContext(),
                    "Members has not been implemented yet",
                    Toast.LENGTH_SHORT).show();
        });

        btnViewGame.setOnClickListener(v -> {
            Toast.makeText(getApplicationContext(),
                    "Games from league has not been implemented yet",
                    Toast.LENGTH_SHORT).show();
        });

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
        Toast.makeText(getApplicationContext(),
                "Rules has not been implemented yet",
                Toast.LENGTH_SHORT).show();
    }
}