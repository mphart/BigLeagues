package com.bigleagues.league.ui;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.bigleagues.base.BaseAuthenticatedActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bigleagues.R;
import com.bigleagues.data.PermissionBits;
import com.bigleagues.data.SessionManager;
import com.bigleagues.league.RuleService;
import com.bigleagues.league.adapter.LeagueRulesAdapter;
import com.bigleagues.league.model.LeagueRule;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

/**
 * Screen for showing the full list of rules for a specific league.
 */
public class LeagueRulesActivity extends BaseAuthenticatedActivity {

    public static final String EXTRA_LEAGUE_ID = "LEAGUE_ID";
    public static final String EXTRA_LEAGUE_NAME = "LEAGUE_NAME";

    private TextView tvSubtitle;
    private TextView tvSummary;
    private TextView tvEmpty;
    private RecyclerView rvRules;
    private MaterialButton btnAddRule;
    private LeagueRulesAdapter rulesAdapter;
    private RuleService ruleService;
    private SessionManager sessionManager;
    private final List<LeagueRule> currentRules = new ArrayList<>();

    private long leagueId;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_league_rules);
        sessionManager = new SessionManager(this);

        leagueId = getIntent().getLongExtra(EXTRA_LEAGUE_ID, -1);
        if (leagueId == -1) {
            Toast.makeText(this, "League context missing", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        String leagueName = getIntent().getStringExtra(EXTRA_LEAGUE_NAME);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        tvSubtitle = findViewById(R.id.tvRulesSubtitle);
        tvSummary = findViewById(R.id.tvRulesSummary);
        tvEmpty = findViewById(R.id.tvRulesEmpty);
        rvRules = findViewById(R.id.rvRulesList);
        btnAddRule = findViewById(R.id.btnAddRule);

        tvSubtitle.setText(!TextUtils.isEmpty(leagueName) ? leagueName : getString(R.string.league_rules_title));

        boolean canModifyRules = sessionManager.hasPermission(PermissionBits.Role.MODIFY_LEAGUE_RULES);
        btnAddRule.setVisibility(canModifyRules ? View.VISIBLE : View.GONE);

        rulesAdapter = new LeagueRulesAdapter(new LeagueRulesAdapter.Listener() {
            @Override
            public void onEdit(@NonNull LeagueRule rule) {
                showRuleDialog(rule.rule, "Edit rule", input -> updateRule(rule, input));
            }

            @Override
            public void onDelete(@NonNull LeagueRule rule) {
                confirmDelete(rule);
            }
        }, canModifyRules);
        rvRules.setLayoutManager(new LinearLayoutManager(this));
        rvRules.setAdapter(rulesAdapter);

        btnAddRule.setOnClickListener(v ->
                showRuleDialog("", "Add rule", input -> createRule(input)));

        ruleService = new RuleService(this);
        loadRules();
    }

    private void loadRules() {
        ruleService.getLeagueRules(leagueId, new RuleService.Callback<List<LeagueRule>>() {
            @Override
            public void onSuccess(List<LeagueRule> data) {
                updateRules(data);
            }

            @Override
            public void onError(int statusCode, String message) {
                Log.e("RULES_LIST", "Failed to load rules: " + statusCode + " " + message);
                updateRules(new ArrayList<>());
                Toast.makeText(LeagueRulesActivity.this, "Unable to load rules", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void updateRules(List<LeagueRule> rules) {
        currentRules.clear();
        if (rules != null) {
            currentRules.addAll(rules);
        }

        rulesAdapter.submitList(new ArrayList<>(currentRules));
        boolean hasRules = !currentRules.isEmpty();
        tvSummary.setText(hasRules ? (currentRules.size() + " rule" + (currentRules.size() == 1 ? "" : "s")) : "No rules yet");
        tvEmpty.setVisibility(hasRules ? View.GONE : View.VISIBLE);
    }

    private void createRule(String text) {
        ruleService.createLeagueRule(leagueId, text, new RuleService.Callback<LeagueRule>() {
            @Override
            public void onSuccess(LeagueRule data) {
                Toast.makeText(LeagueRulesActivity.this, "Rule added", Toast.LENGTH_SHORT).show();
                loadRules();
            }

            @Override
            public void onError(int statusCode, String message) {
                Toast.makeText(LeagueRulesActivity.this, "Unable to add rule", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void updateRule(LeagueRule rule, String text) {
        ruleService.updateLeagueRule(leagueId, rule.id, text, new RuleService.Callback<LeagueRule>() {
            @Override
            public void onSuccess(LeagueRule data) {
                Toast.makeText(LeagueRulesActivity.this, "Rule updated", Toast.LENGTH_SHORT).show();
                loadRules();
            }

            @Override
            public void onError(int statusCode, String message) {
                Log.e("RULE_UPDATE", "Failed to update rule: " + statusCode + " " + message);
                Toast.makeText(LeagueRulesActivity.this, "Unable to update rule", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void deleteRule(LeagueRule rule) {
        ruleService.deleteLeagueRule(leagueId, rule.id, new RuleService.Callback<Void>() {
            @Override
            public void onSuccess(Void data) {
                Toast.makeText(LeagueRulesActivity.this, "Rule removed", Toast.LENGTH_SHORT).show();
                loadRules();
            }

            @Override
            public void onError(int statusCode, String message) {
                Toast.makeText(LeagueRulesActivity.this, "Unable to delete rule", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void confirmDelete(LeagueRule rule) {
        new AlertDialog.Builder(this)
                .setTitle("Delete rule")
                .setMessage("Are you sure you want to delete this rule?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (dialog, which) -> deleteRule(rule))
                .show();
    }

    private void showRuleDialog(String initialText, String title, RuleInputCallback callback) {
        EditText input = new EditText(this);
        input.setText(initialText);
        input.setHint("Rule text");
        input.setMinLines(2);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);

        new AlertDialog.Builder(this)
                .setTitle(title)
                .setView(input)
                .setPositiveButton("Save", (dialog, which) -> {
                    String text = input.getText().toString().trim();
                    if (TextUtils.isEmpty(text)) {
                        Toast.makeText(LeagueRulesActivity.this, "Rule cannot be empty", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    callback.onSubmit(text);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private interface RuleInputCallback {
        void onSubmit(String ruleText);
    }
}

