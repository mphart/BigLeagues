package com.bigleagues.game.ui;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bigleagues.R;
import com.bigleagues.Service;
import com.bigleagues.base.BaseAuthenticatedActivity;
import com.bigleagues.bet.BettingService;
import com.bigleagues.data.PermissionBits;
import com.bigleagues.data.SessionManager;
import com.bigleagues.game.adapter.GameStatsAdapter;
import com.bigleagues.game.api.GameService;
import com.bigleagues.game.api.GameStatsService;
import com.bigleagues.game.model.Game;
import com.bigleagues.game.model.GameStat;
import com.bigleagues.game.model.GameStream;
import com.bigleagues.stream.ui.HostStreamActivity;
import com.bigleagues.stream.ui.ViewStreamActivity;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class SubmitStatsActivity extends BaseAuthenticatedActivity {

    TextView headingText;
    Button addButton, submitButton, backButton;
    RecyclerView statContainer;
    RecyclerView streamsRecycler;
    Spinner spnStatType;
    EditText edtStatValue;
    View streamsSection;
    Button createStreamButton;

    GameStatsService statService;
    GameService gameService;
    BettingService bettingService;
    SessionManager sessionManager;
    Game currGame;

    List<GameStat> statsList;

    long gameID;
    long leagueID;
    long currentUserId;
    private final List<String> requiredStats = new ArrayList<>();
    private boolean requiredStatsLoaded = false;
    private final ArrayList<GameStream> gameStreams = new ArrayList<>();
    private GameStreamsAdapter streamsAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_submit_stats);

        statService = new GameStatsService(this);
        gameService = new GameService(this);
        bettingService = new BettingService(this);
        sessionManager = new SessionManager(this);
        statsList = new ArrayList<>();
        gameID = getIntent().getLongExtra("GAME_ID", -1);
        leagueID = getIntent().getLongExtra("LEAGUE_ID", -1);
        currentUserId = sessionManager.getUserId();

        if (gameID <= 0 || leagueID <= 0) {
            Toast.makeText(this, "Missing game or league context", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        bindViews();
        setOnClickListeners();
        loadGame();
        loadRequiredStats();
    }

    private void bindViews() {
        headingText = findViewById(R.id.textSubmitGameStatsHeader);
        addButton = findViewById(R.id.btnSubmitGameStatsAdd);
        submitButton = findViewById(R.id.btnSubmitGameStatsSubmit);
        backButton = findViewById(R.id.btnSubmitGameStatsBack);
        statContainer = findViewById(R.id.recyclerSubmitStats);
        streamsSection = findViewById(R.id.layout_submitstats_streams_section);
        streamsRecycler = findViewById(R.id.recycler_submitstats_streams);
        createStreamButton = findViewById(R.id.btn_submitstats_create_stream);

        spnStatType = findViewById(R.id.spnSubmitGameStatsType);
        edtStatValue = findViewById(R.id.edtSubmitGameStatsUser);

        String[] states = {"team1Score", "team2Score", "points", "assists", "minutesPlayed"};
        ArrayAdapter<String> stateAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                states
        );
        stateAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spnStatType.setAdapter(stateAdapter);

        headingText.setText("Submit stats for Match #" + gameID);

        statContainer.setLayoutManager(new LinearLayoutManager(SubmitStatsActivity.this));
        GameStatsAdapter adapter = new GameStatsAdapter(SubmitStatsActivity.this, statsList);
        statContainer.setAdapter(adapter);

        streamsRecycler.setLayoutManager(new LinearLayoutManager(this));
        streamsRecycler.setNestedScrollingEnabled(false);
        streamsAdapter = new GameStreamsAdapter(this, gameStreams);
        streamsRecycler.setAdapter(streamsAdapter);
        updateStreamsSectionVisibility();
        createStreamButton.setVisibility(sessionManager.hasPermission(PermissionBits.Role.CREATE_STREAM) ? View.VISIBLE : View.GONE);
    }

    private void loadGame() {
        gameService.getGame(gameID, new GameService.Callback<Game>() {
            @Override
            public void onSuccess(Game data) {
                currGame = data;
                if (currGame != null && currGame.leagueID > 0) {
                    leagueID = currGame.leagueID;
                }
                updateStreamsSectionVisibility();
                if (currGame != null && "IN_PROGRESS".equals(currGame.status)) {
                    fetchGameStreams(currGame.id);
                } else {
                    gameStreams.clear();
                    streamsAdapter.notifyDataSetChanged();
                }
            }

            @Override
            public void onError(int statusCode, String message) {
                Toast.makeText(SubmitStatsActivity.this, "Failed to load game: " + message, Toast.LENGTH_SHORT).show();
                gameStreams.clear();
                streamsAdapter.notifyDataSetChanged();
                updateStreamsSectionVisibility();
                openGames();
            }
        });
    }

    private void loadRequiredStats() {
        bettingService.getRequiredStatsForGame(gameID, new Service.Callback<List<String>>() {
            @Override
            public void onSuccess(List<String> data) {
                requiredStats.clear();
                if (data != null) {
                    for (String stat : data) {
                        if (stat != null && !stat.trim().isEmpty()) {
                            requiredStats.add(stat.trim());
                        }
                    }
                }
                requiredStatsLoaded = true;
            }

            @Override
            public void onError(int statusCode, String message) {
                requiredStatsLoaded = false;
                Toast.makeText(
                        SubmitStatsActivity.this,
                        "Required close-match stats could not load: " + message,
                        Toast.LENGTH_SHORT
                ).show();
            }
        });
    }

    private void fetchGameStreams(long gameId) {
        gameService.getGameStreams(gameId, new GameService.Callback<List<GameStream>>() {
            @Override
            public void onSuccess(List<GameStream> data) {
                gameStreams.clear();
                if (data != null) {
                    gameStreams.addAll(data);
                }
                streamsAdapter.notifyDataSetChanged();
                streamsRecycler.post(() -> {
                    streamsRecycler.requestLayout();
                    streamsSection.requestLayout();
                });
            }

            @Override
            public void onError(int statusCode, String message) {
                Toast.makeText(SubmitStatsActivity.this, message, Toast.LENGTH_SHORT).show();
                gameStreams.clear();
                streamsAdapter.notifyDataSetChanged();
            }
        });
    }

    private void updateStreamsSectionVisibility() {
        boolean show = currGame != null && "IN_PROGRESS".equals(currGame.status);
        streamsSection.setVisibility(show ? View.VISIBLE : View.GONE);
    }

    private void setOnClickListeners() {
        backButton.setOnClickListener(view -> openGames());

        submitButton.setOnClickListener(view -> {
            if (!requiredStatsLoaded) {
                Toast.makeText(
                        SubmitStatsActivity.this,
                        "Required stats have not loaded yet.",
                        Toast.LENGTH_SHORT
                ).show();
                return;
            }

            List<String> missing = findMissingRequiredStats();
            if (!missing.isEmpty()) {
                Toast.makeText(
                        SubmitStatsActivity.this,
                        "Missing required stats: " + joinStats(missing),
                        Toast.LENGTH_LONG
                ).show();
                return;
            }

            submitStatsAndCloseGame();
        });

        addButton.setOnClickListener(view -> {
            String rawValue = edtStatValue.getText().toString().trim();
            if (rawValue.isEmpty()) {
                Toast.makeText(SubmitStatsActivity.this, "Enter a stat value", Toast.LENGTH_SHORT).show();
                return;
            }

            String statName = spnStatType.getSelectedItem().toString();
            long userIdForStat = ("team1Score".equals(statName) || "team2Score".equals(statName))
                    ? -1
                    : currentUserId;

            if (userIdForStat < 0 && !"team1Score".equals(statName) && !"team2Score".equals(statName)) {
                Toast.makeText(SubmitStatsActivity.this, "Please sign in to submit player stats", Toast.LENGTH_SHORT).show();
                return;
            }

            int statValue;
            try {
                statValue = Integer.parseInt(rawValue);
            } catch (NumberFormatException ex) {
                Toast.makeText(SubmitStatsActivity.this, "Enter a valid number", Toast.LENGTH_SHORT).show();
                return;
            }

            statsList.add(new GameStat(
                    -1,
                    gameID,
                    userIdForStat,
                    statName,
                    statValue
            ));
            edtStatValue.setText("");
            if (statContainer.getAdapter() != null) {
                statContainer.getAdapter().notifyItemInserted(statsList.size() - 1);
            }
        });

        createStreamButton.setOnClickListener(view -> {
            long targetLeagueId = currGame != null ? currGame.leagueID : leagueID;
            Intent intent = new Intent(SubmitStatsActivity.this, HostStreamActivity.class);
            intent.putExtra(HostStreamActivity.EXTRA_LEAGUE_ID, targetLeagueId);
            intent.putExtra(HostStreamActivity.EXTRA_GAME_ID, gameID);
            startActivity(intent);
        });
    }

    private void submitStatsAndCloseGame() {
        statService.createStat(statsList, new GameStatsService.Callback<Long>() {
            @Override
            public void onSuccess(Long data) {
                closeGameThenSettleBets();
            }

            @Override
            public void onError(int statusCode, String message) {
                Toast.makeText(SubmitStatsActivity.this, "Failed to save stats: " + message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void closeGameThenSettleBets() {
        if (currGame == null) {
            Toast.makeText(this, "Game is not loaded yet", Toast.LENGTH_SHORT).show();
            return;
        }

        Long winningTeamId = resolveWinningTeamId();
        if (winningTeamId == null) {
            return;
        }

        currGame.result = (int) (long) winningTeamId;
        currGame.status = "COMPLETED";
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            gameService.updateGame(gameID, currGame, new GameService.Callback<Game>() {
                @Override
                public void onSuccess(Game data) {
                    Log.d("Submit Stats", "sucessfully updated the game status");
                    settleBetsAndReturn();
                }

                @Override
                public void onError(int statusCode, String message) {
                    Toast.makeText(SubmitStatsActivity.this, "Failed to close game: " + message, Toast.LENGTH_SHORT).show();
                }
            });
        } else {
            settleBetsAndReturn();
        }
    }

    private Long resolveWinningTeamId() {
        Integer team1Score = null;
        Integer team2Score = null;

        for (GameStat stat : statsList) {
            if (stat == null || stat.statName == null) {
                continue;
            }
            String name = stat.statName.trim();
            if ("team1Score".equals(name)) {
                team1Score = stat.statValue;
            } else if ("team2Score".equals(name)) {
                team2Score = stat.statValue;
            }
        }

        if (team1Score == null || team2Score == null) {
            Toast.makeText(this, "Both team1Score and team2Score are required to close the match", Toast.LENGTH_SHORT).show();
            return null;
        }

        if (team1Score.equals(team2Score)) {
            Toast.makeText(this, "Tie games are not supported for close-match winner selection", Toast.LENGTH_SHORT).show();
            return null;
        }

        return team1Score > team2Score ? currGame.team1ID : currGame.team2ID;
    }

    private void settleBetsAndReturn() {
        bettingService.settleBetsForGame(gameID, new Service.Callback<Void>() {
            @Override
            public void onSuccess(Void ignored) {
                Toast.makeText(SubmitStatsActivity.this, "Stats submitted", Toast.LENGTH_SHORT).show();
                openGames();
            }

            @Override
            public void onError(int statusCode, String message) {
                Toast.makeText(
                        SubmitStatsActivity.this,
                        "Stats submitted, but bets could not settle: " + message,
                        Toast.LENGTH_SHORT
                ).show();
                openGames();
            }
        });
    }

    private void openGames() {
        Intent intent = new Intent(SubmitStatsActivity.this, GamesActivity.class);
        intent.putExtra("LEAGUE_ID", leagueID);
        startActivity(intent);
    }

    private List<String> findMissingRequiredStats() {
        Set<String> submitted = new HashSet<>();
        for (GameStat stat : statsList) {
            if (stat != null && stat.statName != null) {
                submitted.add(stat.statName.trim());
            }
        }

        List<String> missing = new ArrayList<>();
        for (String required : requiredStats) {
            if (!submitted.contains(required)) {
                missing.add(required);
            }
        }
        return missing;
    }

    private String joinStats(List<String> stats) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < stats.size(); i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append(stats.get(i));
        }
        return sb.toString();
    }

    private static class GameStreamsAdapter extends RecyclerView.Adapter<GameStreamsAdapter.Holder> {

        private final SubmitStatsActivity activity;
        private final List<GameStream> streams;

        GameStreamsAdapter(SubmitStatsActivity activity, List<GameStream> streams) {
            this.activity = activity;
            this.streams = streams;
        }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View row = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_game_stream, parent, false);
            return new Holder(row);
        }

        @Override
        public void onBindViewHolder(@NonNull Holder holder, int position) {
            final GameStream stream = streams.get(position);
            holder.idText.setText("Stream " + stream.streamId);
            holder.joinButton.setOnClickListener(view -> {
                long targetLeagueId = activity.currGame != null
                        ? activity.currGame.leagueID
                        : activity.leagueID;
                Intent intent = new Intent(activity, ViewStreamActivity.class);
                intent.putExtra(ViewStreamActivity.EXTRA_LEAGUE_ID, targetLeagueId);
                intent.putExtra(ViewStreamActivity.EXTRA_STREAM_ID, stream.streamId);
                activity.startActivity(intent);
            });
        }

        @Override
        public int getItemCount() {
            return streams.size();
        }

        static class Holder extends RecyclerView.ViewHolder {
            final TextView idText;
            final Button joinButton;

            Holder(@NonNull View itemView) {
                super(itemView);
                idText = itemView.findViewById(R.id.txt_stream_id);
                joinButton = itemView.findViewById(R.id.btn_stream_join);
            }
        }
    }
}
