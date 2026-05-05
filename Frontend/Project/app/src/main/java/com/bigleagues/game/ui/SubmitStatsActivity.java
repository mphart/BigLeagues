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

import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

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
    SessionManager sessionManager;
    Game currGame;

    List<GameStat> statsList;

    long gameID;
    long leagueID;
    long currentUserId;
    private final ArrayList<GameStream> gameStreams = new ArrayList<>();
    private GameStreamsAdapter streamsAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_submit_stats);

        statService = new GameStatsService(this);
        gameService = new GameService(this);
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
        createStreamButton.setVisibility(sessionManager.hasPermission(PermissionBits.Role.CREATE_STREAM) ? View.VISIBLE : View.GONE);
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
                statService.createStat(statsList, new GameStatsService.Callback<Long>(){
                    @Override
                    public void onSuccess(Long data) {
                        Intent intent = new Intent(SubmitStatsActivity.this, GamesActivity.class);
                        intent.putExtra("LEAGUE_ID", leagueID);
                        startActivity(intent);
                    }
                    @Override
                    public void onError(int statusCode, String message) {
                        Toast.makeText(SubmitStatsActivity.this, "Failed to POST: "+message, Toast.LENGTH_SHORT).show();
                        Intent intent = new Intent(SubmitStatsActivity.this, GamesActivity.class);
                        intent.putExtra("LEAGUE_ID", leagueID);
                        startActivity(intent);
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

                Intent intent = new Intent(SubmitStatsActivity.this, GamesActivity.class);
                intent.putExtra("LEAGUE_ID", leagueID);
                startActivity(intent);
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
            int streamCount
    ) {
        try {
            JSONObject data = new JSONObject();
            data.put("gameId", gameIdValue);
            data.put("leagueId", leagueIdValue);
            data.put("status", status == null ? JSONObject.NULL : status);
            data.put("extra", extra == null ? JSONObject.NULL : String.valueOf(extra));
            data.put("streamCount", streamCount);

            JSONObject payload = new JSONObject();
            payload.put("sessionId", DEBUG_SESSION_ID);
            payload.put("runId", DEBUG_RUN_ID);
            payload.put("hypothesisId", hypothesisId);
            payload.put("location", location);
            payload.put("message", message);
            payload.put("data", data);
            payload.put("timestamp", System.currentTimeMillis());

            boolean wrote = false;
            try (FileWriter fw = new FileWriter(new File(DEBUG_WORKSPACE_LOG_PATH), true)) {
                fw.write(payload.toString());
                fw.write("\n");
                wrote = true;
            } catch (IOException ignored) {
            }
            if (!wrote) {
                try (FileWriter fw = new FileWriter(new File(getFilesDir().getParentFile(), DEBUG_LOG_FILE), true)) {
                    fw.write(payload.toString());
                    fw.write("\n");
                }
            }

            final String payloadStr = payload.toString();
            new Thread(() -> {
                HttpURLConnection conn = null;
                try {
                    URL url = new URL(DEBUG_INGEST_URL);
                    conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("POST");
                    conn.setRequestProperty("Content-Type", "application/json");
                    conn.setRequestProperty("X-Debug-Session-Id", DEBUG_SESSION_ID);
                    conn.setDoOutput(true);
                    try (OutputStream os = conn.getOutputStream()) {
                        os.write(payloadStr.getBytes());
                    }
                    conn.getResponseCode();
                } catch (IOException ignored) {
                } finally {
                    if (conn != null) {
                        conn.disconnect();
                    }
                }
            }).start();
        } catch (JSONException | IOException ignored) {
        }
    }
}

