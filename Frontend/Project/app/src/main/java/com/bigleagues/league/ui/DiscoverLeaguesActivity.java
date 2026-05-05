package com.bigleagues.league.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.bigleagues.R;
import com.bigleagues.league.LeagueService;
import com.bigleagues.league.model.League;
import com.bigleagues.navigation.BottomNavHelper;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;
import java.util.List;

public class DiscoverLeaguesActivity extends AppCompatActivity {
    private EditText edtSport, edtState, edtZipcode;
    private MaterialButton btnSearch, btnClear, btnToggleFilters;
    private TextView tvSearchStatus;
    private LinearLayout filterContent, resultsList;
    private LeagueService leagueService;
    private final List<League> results = new ArrayList<>();
    private boolean filtersExpanded = true;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_discover_leagues);

        leagueService = new LeagueService(this);
        bindViews();
        setupClickListeners();
        loadNearbyDefaults();
        BottomNavHelper.setup(this, BottomNavHelper.TAB_NONE);
    }

    private void bindViews() {
        edtSport = findViewById(R.id.edtDiscoverSport);
        edtState = findViewById(R.id.edtDiscoverState);
        edtZipcode = findViewById(R.id.edtDiscoverZipcode);
        btnSearch = findViewById(R.id.btnDiscoverSearch);
        btnClear = findViewById(R.id.btnDiscoverClear);
        btnToggleFilters = findViewById(R.id.btnToggleFilters);
        tvSearchStatus = findViewById(R.id.tvDiscoverStatus);
        filterContent = findViewById(R.id.filterContent);
        resultsList = findViewById(R.id.discoverResultsList);
    }

    private void setupClickListeners() {
        btnSearch.setOnClickListener(v -> searchLeagues());
        btnToggleFilters.setOnClickListener(v -> toggleFilters());
        btnClear.setOnClickListener(v -> {
            edtSport.setText("");
            edtState.setText("");
            edtZipcode.setText("");
            searchLeagues();
        });
    }

    private void loadNearbyDefaults() {
        tvSearchStatus.setText("Finding leagues near your area...");
        leagueService.getMyLeagues(new LeagueService.Callback<List<League>>() {
            @Override
            public void onSuccess(List<League> data) {
                League seed = firstLeagueWithArea(data);
                if (seed != null) {
                    if (seed.state != null && !seed.state.trim().isEmpty()) {
                        edtState.setText(seed.state.trim());
                    }
                    if (seed.zipcode > 0) {
                        edtZipcode.setText(String.valueOf(seed.zipcode));
                    }
                    searchLeagues();
                    return;
                }

                tvSearchStatus.setText("Showing all leagues. Add filters to narrow your search.");
                searchLeagues();
            }

            @Override
            public void onError(int statusCode, String message) {
                tvSearchStatus.setText("Showing all leagues. Add filters to narrow your search.");
                searchLeagues();
            }
        });
    }

    private void searchLeagues() {
        String zipcode = edtZipcode.getText().toString().trim();
        if (!zipcode.isEmpty() && !zipcode.matches("\\d+")) {
            tvSearchStatus.setText("Zipcode must only contain numbers.");
            return;
        }

        tvSearchStatus.setText("Searching leagues...");
        resultsList.removeAllViews();
        leagueService.searchLeagues(
                zipcode,
                edtState.getText().toString(),
                edtSport.getText().toString(),
                new LeagueService.Callback<List<League>>() {
                    @Override
                    public void onSuccess(List<League> data) {
                        results.clear();
                        if (data != null) {
                            results.addAll(data);
                        }
                        renderResults();
                    }

                    @Override
                    public void onError(int statusCode, String message) {
                        results.clear();
                        resultsList.removeAllViews();
                        tvSearchStatus.setText(friendlyConnectionMessage(statusCode));
                    }
                }
        );
    }

    private League firstLeagueWithArea(List<League> leagues) {
        if (leagues == null) {
            return null;
        }

        for (League league : leagues) {
            if (league == null) {
                continue;
            }
            boolean hasState = league.state != null && !league.state.trim().isEmpty();
            boolean hasZipcode = league.zipcode > 0;
            if (hasState || hasZipcode) {
                return league;
            }
        }
        return null;
    }

    private void toggleFilters() {
        filtersExpanded = !filtersExpanded;
        filterContent.setVisibility(filtersExpanded ? View.VISIBLE : View.GONE);
        btnToggleFilters.setText(filtersExpanded ? "Hide" : "Show");
    }

    private void renderResults() {
        resultsList.removeAllViews();
        if (results.isEmpty()) {
            tvSearchStatus.setText("No leagues found. Try a different search.");
            return;
        }

        tvSearchStatus.setText(results.size() == 1 ? "1 league found" : results.size() + " leagues found");
        for (League league : results) {
            resultsList.addView(createLeagueCard(league));
        }
    }

    private MaterialCardView createLeagueCard(League league) {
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
        card.setOnClickListener(v -> openLeague(league));

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(16), dp(16), dp(16));

        TextView tvTitle = new TextView(this);
        tvTitle.setText(displayLeagueName(league));
        tvTitle.setTextSize(18);
        tvTitle.setTextColor(getColorFromAttr(com.google.android.material.R.attr.colorOnSurface));
        tvTitle.setTypeface(tvTitle.getTypeface(), android.graphics.Typeface.BOLD);
        content.addView(tvTitle);

        TextView tvSubtitle = new TextView(this);
        tvSubtitle.setText(leagueSubtitle(league));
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
            tvSearchStatus.setText("League data is missing. Please search again.");
            return;
        }

        Intent intent = new Intent(this, LeagueActivity.class);
        intent.putExtra("LEAGUE_ID", league.id);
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

    private String friendlyConnectionMessage(int statusCode) {
        if (statusCode == -1) {
            return "Can't connect to Big Leagues. Check your connection and try again.";
        }
        if (statusCode == 401) {
            return "Your session expired. Please sign in again.";
        }
        if (statusCode == 403) {
            return "You do not have permission to search leagues yet.";
        }
        return "Can't search leagues right now. Please try again.";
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
