package com.bigleagues.league.ui;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bigleagues.R;
import com.bigleagues.league.LeagueService;
import com.bigleagues.league.model.League;
import com.bigleagues.league.model.LeagueRuleText;
import com.bigleagues.league.adapter.RulesPreviewAdapter;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

public class LeagueActivity extends AppCompatActivity {

    // Top section
    private TextView tvLeagueName;
    private TextView tvSportTitle;
    private TextView tvLeagueMeta;
    private TextView tvLeagueStatus;

    // Actions
    private MaterialButton btnLeagueChat;
    private MaterialButton btnViewMembers;
    private MaterialButton btnViewRules;

    // Rules preview
    private RecyclerView rvRulesPreview;
    private MaterialButton btnSeeAllRules;

    private RulesPreviewAdapter rulesAdapter;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_league);

        bindViews();
        setupRulesPreview();

        // TODO: Replace with however you fetch your League (API/intent/repo)
        League league = getLeagueFromIntentOrMock();

        if (league != null) {
            renderLeague(league);
        }

        setupClickListeners(league);
    }

    private void bindViews() {
        tvLeagueName = findViewById(R.id.tvLeagueName);
        tvSportTitle = findViewById(R.id.tvSportTitle);
        tvLeagueMeta = findViewById(R.id.tvLeagueMeta);
        tvLeagueStatus = findViewById(R.id.tvLeagueStatus);

        btnLeagueChat = findViewById(R.id.btnLeagueChat);
        btnViewMembers = findViewById(R.id.btnViewMembers);
        btnViewRules = findViewById(R.id.btnViewRules);

        rvRulesPreview = findViewById(R.id.rvRulesPreview);
        btnSeeAllRules = findViewById(R.id.btnSeeAllRules);
    }

    private void setupRulesPreview() {
        rulesAdapter = new RulesPreviewAdapter(rule -> {
            // Optional: open rule detail screen or expand/collapse
            // For now, do nothing or show a dialog.
        });

        rvRulesPreview.setLayoutManager(new LinearLayoutManager(this));
        rvRulesPreview.setAdapter(rulesAdapter);
        rvRulesPreview.setNestedScrollingEnabled(false);
    }

    private void renderLeague(League league) {
        tvLeagueName.setText(league.name != null ? league.name : "League");

        // You didn’t include sport in the model; set from league name, intent extra, or default:
        // If you *do* have sport elsewhere, plug it in here.
        tvSportTitle.setText("Sport: Basketball"); // TODO replace with real sport source

        String meta = "Season: " + league.season
                + " • " + league.teamCount + " teams"
                + " • " + league.location + ", " + league.state + " " + league.zipcode;
        tvLeagueMeta.setText(meta);

        String commissionerText = "Commissioner ID: " + (league.commissionerId != null ? league.commissionerId : "N/A");
        // You can also add draft/week info if you have it.
        tvLeagueStatus.setText(commissionerText);

        // Rules preview list (top 3)
        List<LeagueRuleText> preview = buildRulesPreview(league, 3);
        rulesAdapter.submitList(preview);

        // If there are no rules, you may want to hide the section/buttons:
        boolean hasRules = league.rules != null
                && league.rules.ruleBook != null
                && !league.rules.ruleBook.isEmpty();

        rvRulesPreview.setAlpha(hasRules ? 1f : 0.6f);
        btnSeeAllRules.setEnabled(hasRules);
        btnViewRules.setEnabled(hasRules);
    }

    private List<LeagueRuleText> buildRulesPreview(League league, int maxCount) {
        if (league == null || league.rules == null || league.rules.ruleBook == null) {
            return new ArrayList<>();
        }
        List<LeagueRuleText> all = league.rules.ruleBook;
        int end = Math.min(maxCount, all.size());
        return new ArrayList<>(all.subList(0, end));
    }

    private void setupClickListeners(@Nullable League league) {
        btnLeagueChat.setOnClickListener(v -> {
            // TODO: startActivity(new Intent(this, LeagueChatActivity.class));
            League l = new League(
                    "Sunday Soccer",
                    "SOCCER",
                    "IA",
                    50010,
                    42L
            );

            LeagueService s = new LeagueService(this);
            s.createLeague(l, new LeagueService.Callback<League>() {
                public void onSuccess(League data) {
                    Toast.makeText(LeagueActivity.this, "League created!", Toast.LENGTH_SHORT).show();
                }

                public void onError(int statusCode, String message) {
                    Toast.makeText(LeagueActivity.this, message, Toast.LENGTH_LONG).show();
                    Log.d("CREATE", "onError: " + message);
                }
            });
        });

        btnViewMembers.setOnClickListener(v -> {
            // TODO: startActivity(new Intent(this, MembersActivity.class));
        });

        btnViewRules.setOnClickListener(v -> openRules(league));
        btnSeeAllRules.setOnClickListener(v -> openRules(league));
    }

    private void openRules(@Nullable League league) {
        // TODO: Create a RulesActivity that shows ALL rules and the structured settings
        Toast.makeText(getApplicationContext(),
                "Rules has not been implemented yet",
                Toast.LENGTH_SHORT).show();
    }

    private League getLeagueFromIntentOrMock() {
        // Option A: you passed a JSON string extra and use Gson to decode it
        // String json = getIntent().getStringExtra("league_json");
        // return new Gson().fromJson(json, League.class);

        // Option B: temporarily return null and load from API async
        return null;
    }
}