package com.bigleagues.game.ui;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bigleagues.R;
import com.bigleagues.bet.BettingService;
import com.bigleagues.data.SessionManager;
import com.bigleagues.game.adapter.GameStatsAdapter;
import com.bigleagues.game.api.GameService;
import com.bigleagues.game.api.GameStatsService;
import com.bigleagues.game.model.Game;
import com.bigleagues.game.model.GameStat;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class SubmitStatsActivity extends AppCompatActivity {

    TextView headingText;
    Button addButton, submitButton, backButton;
    RecyclerView statContainer;
    Spinner spnStatType;
    EditText edtStatValue;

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

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_submit_stats);

        statService = new GameStatsService(this);
        gameService = new GameService(this);
        bettingService = new BettingService(this);
        sessionManager = new SessionManager(this);
        statsList = new ArrayList<GameStat>();
        gameID = getIntent().getLongExtra("GAME_ID", -1);
        leagueID = getIntent().getLongExtra("LEAGUE_ID", -1);
        currentUserId = sessionManager.getUserId();

        if (gameID <= 0 || leagueID <= 0) {
            Toast.makeText(this, "Missing game or league context", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        gameService.getGame(gameID, new GameService.Callback<Game>() {
                    @Override
                    public void onSuccess(Game data) {
                        currGame = data;
                    }
                    @Override
                    public void onError(int statusCode, String message) {
                        Toast.makeText(SubmitStatsActivity.this, "Failed to GET: "+message, Toast.LENGTH_SHORT).show();
                        Intent intent = new Intent(SubmitStatsActivity.this, GamesActivity.class);
                        intent.putExtra("LEAGUE_ID", leagueID);
                        startActivity(intent);
                    }
                });

        bettingService.getRequiredStatsForGame(gameID, new BettingService.Callback<List<String>>() {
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
                        "Failed to load required close-match stats: " + message,
                        Toast.LENGTH_SHORT
                ).show();
            }
        });

        // Initializing UI components
        bindViews();

        setOnClickListeners();
    }

    private void bindViews(){
        headingText = findViewById(R.id.textSubmitGameStatsHeader);
        addButton = findViewById(R.id.btnSubmitGameStatsAdd);
        submitButton = findViewById(R.id.btnSubmitGameStatsSubmit);
        backButton = findViewById(R.id.btnSubmitGameStatsBack);
        statContainer = findViewById(R.id.recyclerSubmitStats);

        spnStatType = findViewById(R.id.spnSubmitGameStatsType);
        edtStatValue = findViewById(R.id.edtSubmitGameStatsUser);

        String[] states = {"team1Score","team2Score","points","assists","minutesPlayed"};
        ArrayAdapter<String> stateAdapter =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_spinner_item,
                        states
                );
        stateAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spnStatType.setAdapter(stateAdapter);

        headingText.setText("Submit stats for Match #"+gameID);

        statContainer.setLayoutManager(new LinearLayoutManager(SubmitStatsActivity.this));
        GameStatsAdapter adapter = new GameStatsAdapter(SubmitStatsActivity.this, statsList);
        statContainer.setAdapter(adapter);
    }

    private void setOnClickListeners(){

        backButton.setOnClickListener(new View.OnClickListener(){
            @Override
            public void onClick(View view) {
                Intent intent = new Intent(SubmitStatsActivity.this, GamesActivity.class);
                intent.putExtra("LEAGUE_ID", leagueID);
                startActivity(intent);
            }
        });

        submitButton.setOnClickListener(new View.OnClickListener(){
            @Override
            public void onClick(View view) {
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

                statService.createStat(statsList, new GameStatsService.Callback<Long>(){
                    @Override
                    public void onSuccess(Long data) {
                        bettingService.settleBetsForGame(gameID, new BettingService.Callback<Void>() {
                            @Override
                            public void onSuccess(Void ignored) {
                                // Settling is best-effort for this screen flow.
                            }

                            @Override
                            public void onError(int statusCode, String message) {
                                Toast.makeText(
                                        SubmitStatsActivity.this,
                                        "Stats submitted, but failed to settle bets: " + message,
                                        Toast.LENGTH_SHORT
                                ).show();
                            }
                        });
                        Intent intent = new Intent(SubmitStatsActivity.this, GamesActivity.class);
                        intent.putExtra("LEAGUE_ID", leagueID);
                        startActivity(intent);
                    }
                    @Override
                    public void onError(int statusCode, String message) {
                        Toast.makeText(SubmitStatsActivity.this, "Failed to POST: "+message, Toast.LENGTH_SHORT).show();
                    }
                });

                currGame.status = "COMPLETED";
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    gameService.updateGame(gameID, currGame, new GameService.Callback<Game>(){
                        @Override
                        public void onSuccess(Game data) {}
                        @Override
                        public void onError(int statusCode, String message) {
                            Toast.makeText(SubmitStatsActivity.this, "Failed to UPDATE: "+message, Toast.LENGTH_SHORT).show();
                        }
                    });
                }
            }
        });

        addButton.setOnClickListener(new View.OnClickListener(){
            @Override
            public void onClick(View view) {
                String statName = spnStatType.getSelectedItem().toString();
                long userIdForStat = ("team1Score".equals(statName) || "team2Score".equals(statName))
                        ? -1
                        : currentUserId;

                if (userIdForStat < 0 && !"team1Score".equals(statName) && !"team2Score".equals(statName)) {
                    Toast.makeText(SubmitStatsActivity.this, "Please sign in to submit player stats", Toast.LENGTH_SHORT).show();
                    return;
                }

                statsList.add(new GameStat(
                     -1, // don't know the id
                    gameID,
                    userIdForStat,
                    statName,
                    Integer.parseInt(edtStatValue.getText().toString())
                ));
                edtStatValue.setText("");
                statContainer.getAdapter().notifyDataSetChanged();
                statContainer.getAdapter().notifyItemInserted(statsList.size() - 1);
            }
        });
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
}
