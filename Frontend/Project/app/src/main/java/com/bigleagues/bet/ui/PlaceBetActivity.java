package com.bigleagues.bet.ui;

import android.os.Bundle;
import android.text.InputType;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bigleagues.R;
import com.bigleagues.Service;
import com.bigleagues.bet.BettingService;
import com.bigleagues.bet.model.Bet;
import com.bigleagues.bet.model.BettingLine;
import com.bigleagues.data.PermissionBits;
import com.bigleagues.data.SessionManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class PlaceBetActivity extends AppCompatActivity {

    public static final String EXTRA_GAME_ID = "GAME_ID";
    public static final String EXTRA_TEAM1_ID = "TEAM1_ID";
    public static final String EXTRA_TEAM2_ID = "TEAM2_ID";

    private ImageButton backButton;
    private RecyclerView recyclerView;
    private TextView emptyView;

    private BettingService betService;
    private long gameId = -1;
    private long team1Id = -1;
    private long team2Id = -1;

    private final List<BetLineRow> lineRows = new ArrayList<>();
    private BettingLinesAdapter adapter;

    /** One row in the list (spread, moneyline, or player prop). */
    static final class BetLineRow {
        final String title;
        final String detail;
        /** Sent as {@link Bet#getStatName()} / API {@code betType}. */
        final String betType;
        final long targetTeamId;
        final long targetPlayerId;
        /** Backend payload for {@code betType=PLAYER_STAT} (e.g. "points"). */
        final String playerStatName;

        BetLineRow(
                String title,
                String detail,
                String betType,
                long targetTeamId,
                long targetPlayerId,
                String playerStatName
        ) {
            this.title = title;
            this.detail = detail;
            this.betType = betType;
            this.targetTeamId = targetTeamId;
            this.targetPlayerId = targetPlayerId;
            this.playerStatName = playerStatName;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_bet_place);

        SessionManager sessionManager = new SessionManager(this);
        if (!sessionManager.hasPermission(PermissionBits.Role.BET)) {
            Toast.makeText(this, "Betting is not available for this account", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        gameId = getIntent().getLongExtra(EXTRA_GAME_ID, -1);
        team1Id = getIntent().getLongExtra(EXTRA_TEAM1_ID, -1);
        team2Id = getIntent().getLongExtra(EXTRA_TEAM2_ID, -1);

        if (gameId <= 0) {
            Toast.makeText(this, "Missing game", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        betService = new BettingService(this);

        backButton = findViewById(R.id.placebetBtnBack);
        recyclerView = findViewById(R.id.recycler_betting_lines);
        emptyView = findViewById(R.id.txt_placebet_empty);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new BettingLinesAdapter();
        recyclerView.setAdapter(adapter);

        backButton.setOnClickListener(v -> finish());

        loadBettingLines();
    }

    private void loadBettingLines() {
        betService.getBettingLines(gameId, new Service.Callback<BettingLine>() {
            @Override
            public void onSuccess(BettingLine line) {
                lineRows.clear();
                lineRows.addAll(rowsFromBettingLine(line));
                adapter.notifyDataSetChanged();
                boolean empty = lineRows.isEmpty();
                emptyView.setVisibility(empty ? View.VISIBLE : View.GONE);
                recyclerView.setVisibility(empty ? View.GONE : View.VISIBLE);
            }

            @Override
            public void onError(int statusCode, String message) {
                Toast.makeText(PlaceBetActivity.this,
                        message != null && !message.isEmpty() ? message : "Could not load lines",
                        Toast.LENGTH_LONG).show();
                lineRows.clear();
                adapter.notifyDataSetChanged();
                emptyView.setVisibility(View.VISIBLE);
                recyclerView.setVisibility(View.GONE);
            }
        });
    }

    private List<BetLineRow> rowsFromBettingLine(BettingLine line) {
        List<BetLineRow> rows = new ArrayList<>();
        if (line.getTeam1MoneyLine() != null && team1Id > 0) {
            rows.add(new BetLineRow(
                    "Team 1 win",
                    "Moneyline: " + formatAmericanOdds(line.getTeam1MoneyLine()),
                    "TEAM_WIN",
                    team1Id,
                    -1,
                    null
            ));
        }
        if (line.getTeam2MoneyLine() != null && team2Id > 0) {
            rows.add(new BetLineRow(
                    "Team 2 win",
                    "Moneyline: " + formatAmericanOdds(line.getTeam2MoneyLine()),
                    "TEAM_WIN",
                    team2Id,
                    -1,
                    null
            ));
        }
        for (Map.Entry<String, Double> e : line.getPlayerStatLines().entrySet()) {
            String key = e.getKey();
            long pid = parseLeadingPlayerId(key);
            String statName = parseStatNameFromKey(key);
            if (pid <= 0 || statName == null || statName.trim().isEmpty()) {
                continue;
            }

            rows.add(new BetLineRow(
                    statName,
                    "Line: " + formatNumber(e.getValue()),
                    "PLAYER_STAT",
                    -1,
                    pid,
                    statName
            ));
        }
        return rows;
    }

    private static String formatSpread(double v) {
        if (v == Math.rint(v)) {
            return String.format(Locale.US, "%+.0f", v);
        }
        return String.format(Locale.US, "%+.1f", v);
    }

    private static String formatAmericanOdds(int ml) {
        return ml > 0 ? ("+" + ml) : String.valueOf(ml);
    }

    private static String formatNumber(double v) {
        if (v == Math.rint(v)) {
            return String.format(Locale.US, "%.0f", v);
        }
        return String.format(Locale.US, "%.1f", v);
    }

    /** Parses {@code "42_points"} style keys to {@code 42}; otherwise {@code -1}. */
    private static long parseLeadingPlayerId(String key) {
        if (key == null || key.isEmpty()) {
            return -1;
        }
        int us = key.indexOf('_');
        String prefix = us >= 0 ? key.substring(0, us) : key;
        try {
            return Long.parseLong(prefix);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /** Parses {@code "42_points"} style keys to {@code "points"}; otherwise {@code ""}. */
    private static String parseStatNameFromKey(String key) {
        if (key == null || key.isEmpty()) {
            return "";
        }
        int us = key.indexOf('_');
        if (us < 0 || us >= key.length() - 1) {
            return "";
        }
        return key.substring(us + 1);
    }

    private void promptWagerAndPlace(BetLineRow row) {
        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setHint("Amount");

        boolean isPlayerBet = "PLAYER_STAT".equals(row.betType)
                && row.playerStatName != null
                && row.targetPlayerId > 0;

        // Only used for player bets; default to OVER if user doesn't change it.
        final String[] statDirection = new String[] {"OVER"};

        FrameLayout wrapper = new FrameLayout(this);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        wrapper.setPadding(pad, pad / 2, pad, 0);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.addView(input);

        if (isPlayerBet) {
            RadioGroup directionGroup = new RadioGroup(this);
            directionGroup.setOrientation(RadioGroup.HORIZONTAL);

            RadioButton overBtn = new RadioButton(this);
            overBtn.setText("OVER");
            overBtn.setId(View.generateViewId());

            RadioButton underBtn = new RadioButton(this);
            underBtn.setText("UNDER");
            underBtn.setId(View.generateViewId());

            directionGroup.addView(overBtn);
            directionGroup.addView(underBtn);
            directionGroup.check(overBtn.getId());

            directionGroup.setOnCheckedChangeListener((group, checkedId) ->
                    statDirection[0] = (checkedId == overBtn.getId()) ? "OVER" : "UNDER"
            );

            content.addView(directionGroup);
        }

        wrapper.addView(content);

        new AlertDialog.Builder(this)
                .setTitle("Place bet")
                .setMessage(row.title + "\n" + row.detail)
                .setView(wrapper)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton("Place", (d, w) -> {
                    String raw = input.getText().toString().trim();
                    if (raw.isEmpty()) {
                        Toast.makeText(this, "Enter an amount", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    int amount;
                    try {
                        amount = Integer.parseInt(raw);
                    } catch (NumberFormatException ex) {
                        Toast.makeText(this, "Invalid amount", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (amount <= 0) {
                        Toast.makeText(this, "Amount must be positive", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    submitBet(row, amount, statDirection[0]);
                })
                .show();
    }

    private void submitBet(BetLineRow row, int amount, String statDirection) {
        long tid = row.targetTeamId > 0 ? row.targetTeamId : -1;
        long pid = row.targetPlayerId > 0 ? row.targetPlayerId : -1;
        Bet b;
        if ("PLAYER_STAT".equals(row.betType)) {
            b = new Bet(
                    0,
                    row.betType,
                    -1,
                    amount,
                    "PENDING",
                    gameId,
                    tid,
                    pid,
                    row.playerStatName,
                    statDirection
            );
        } else {
            b = new Bet(
                    0,
                    row.betType,
                    -1,
                    amount,
                    "PENDING",
                    gameId,
                    tid,
                    pid
            );
        }
        betService.createBet(b, new Service.Callback<Bet>() {
            @Override
            public void onSuccess(Bet data) {
                Toast.makeText(PlaceBetActivity.this, "Bet placed", Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onError(int statusCode, String message) {
                Log.d("Betting", "createBet error: " + message);
                Toast.makeText(PlaceBetActivity.this,
                        message != null && !message.isEmpty() ? message : "Could not place bet",
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    private class BettingLinesAdapter extends RecyclerView.Adapter<BettingLinesAdapter.Holder> {

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_betting_line_row, parent, false);
            return new Holder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull Holder holder, int position) {
            BetLineRow row = lineRows.get(position);
            holder.title.setText(row.title);
            holder.detail.setText(row.detail);
            holder.betBtn.setOnClickListener(v -> promptWagerAndPlace(row));
        }

        @Override
        public int getItemCount() {
            return lineRows.size();
        }

        class Holder extends RecyclerView.ViewHolder {
            final TextView title;
            final TextView detail;
            final View betBtn;

            Holder(@NonNull View itemView) {
                super(itemView);
                title = itemView.findViewById(R.id.txt_bet_line_title);
                detail = itemView.findViewById(R.id.txt_bet_line_detail);
                betBtn = itemView.findViewById(R.id.btn_bet_line_place);
            }
        }
    }
}
