package com.bigleagues.game.ui;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.bigleagues.base.BaseAuthenticatedActivity;
import androidx.annotation.NonNull;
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
import com.bigleagues.game.model.GameStream;
import com.bigleagues.stream.ui.HostStreamActivity;
import com.bigleagues.stream.ui.ViewStreamActivity;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class SubmitStatsActivity extends BaseAuthenticatedActivity {
    private static final String DEBUG_LOG_FILE = "debug-092281.log";
    private static final String DEBUG_WORKSPACE_LOG_PATH = "C:\\Users\\Mason\\Desktop\\coms309\\2_sc_7\\Frontend\\Project\\debug-092281.log";
    private static final String DEBUG_SESSION_ID = "092281";
    private static final String DEBUG_RUN_ID = "pre-fix-1";
    private static final String DEBUG_INGEST_URL = "http://127.0.0.1:7883/ingest/1d5c4f9a-22df-4192-9355-7d2909996d3e";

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
        statsList = new ArrayList<GameStat>();
        gameID = getIntent().getLongExtra("GAME_ID", -1);
        leagueID = getIntent().getLongExtra("LEAGUE_ID", -1);
        currentUserId = sessionManager.getUserId();

        if (gameID <= 0 || leagueID <= 0) {
            Toast.makeText(this, "Missing game or league context", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        // #region agent log
        debugLog("H1", "SubmitStatsActivity:onCreate", "Entered activity with context ids", gameID, leagueID, null, -1, -1);
        // #endregion

        // Initializing UI components
        bindViews();
        setOnClickListeners();

        gameService.getGame(gameID, new GameService.Callback<Game>() {
                    @Override
                    public void onSuccess(Game data) {
                        currGame = data;
                        // #region agent log
                        debugLog("H2", "SubmitStatsActivity:getGame:onSuccess", "Game loaded and status received", gameID, leagueID, currGame.status, currGame.id, gameStreams.size());
                        // #endregion
                        updateStreamsSectionVisibility();
                        if ("IN_PROGRESS".equals(currGame.status)) {
                            fetchGameStreams(currGame.id);
                        } else {
                            gameStreams.clear();
                            streamsAdapter.notifyDataSetChanged();
                        }
                    }
                    @Override
                    public void onError(int statusCode, String message) {
                        Toast.makeText(SubmitStatsActivity.this, "Failed to GET: "+message, Toast.LENGTH_SHORT).show();
                        gameStreams.clear();
                        streamsAdapter.notifyDataSetChanged();
                        updateStreamsSectionVisibility();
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
        streamsSection = findViewById(R.id.layout_submitstats_streams_section);
        streamsRecycler = findViewById(R.id.recycler_submitstats_streams);
        createStreamButton = findViewById(R.id.btn_submitstats_create_stream);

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

        streamsRecycler.setLayoutManager(new LinearLayoutManager(this));
        streamsAdapter = new GameStreamsAdapter(this, gameStreams);
        streamsRecycler.setAdapter(streamsAdapter);
        updateStreamsSectionVisibility();
    }

    private void fetchGameStreams(long gameId) {
        // #region agent log
        debugLog("H3", "SubmitStatsActivity:fetchGameStreams:start", "Fetching streams for game", gameId, leagueID, currGame != null ? currGame.status : null, -1, gameStreams.size());
        // #endregion
        gameService.getGameStreams(gameId, new GameService.Callback<List<GameStream>>() {
            @Override
            public void onSuccess(List<GameStream> data) {
                gameStreams.clear();
                gameStreams.addAll(data);
                streamsAdapter.notifyDataSetChanged();
                // #region agent log
                String firstId = (data != null && !data.isEmpty() && data.get(0) != null) ? data.get(0).streamId : null;
                debugLog("H4", "SubmitStatsActivity:fetchGameStreams:onSuccess", "Streams callback returned and adapter notified", gameId, leagueID, currGame != null ? currGame.status : null, firstId, gameStreams.size());
                // #endregion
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
        // #region agent log
        debugLog("H5", "SubmitStatsActivity:updateStreamsSectionVisibility", "Evaluated streams section visibility", gameID, leagueID, currGame != null ? currGame.status : null, show, gameStreams.size());
        // #endregion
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

        createStreamButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                long targetLeagueId = currGame != null ? currGame.leagueID : leagueID;
                Intent intent = new Intent(SubmitStatsActivity.this, HostStreamActivity.class);
                intent.putExtra(HostStreamActivity.EXTRA_LEAGUE_ID, targetLeagueId);
                intent.putExtra(HostStreamActivity.EXTRA_GAME_ID, gameID);
                startActivity(intent);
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
            holder.idText.setText("ID: " + stream.streamId);
            holder.joinButton.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    long targetLeagueId = activity.currGame != null
                            ? activity.currGame.leagueID
                            : activity.leagueID;
                    Intent intent = new Intent(activity, ViewStreamActivity.class);
                    intent.putExtra(ViewStreamActivity.EXTRA_LEAGUE_ID, targetLeagueId);
                    intent.putExtra(ViewStreamActivity.EXTRA_STREAM_ID, stream.streamId);
                    activity.startActivity(intent);
                }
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

    private void debugLog(
            String hypothesisId,
            String location,
            String message,
            long gameIdValue,
            long leagueIdValue,
            String status,
            Object extra,
            int streamCount) {}
}