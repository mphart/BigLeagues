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

import com.bigleagues.base.BaseAuthenticatedActivity;

import com.bigleagues.R;
import com.bigleagues.data.PermissionBits;
import com.bigleagues.data.SessionManager;
import com.bigleagues.game.api.GameService;
import com.bigleagues.game.model.Game;
import com.bigleagues.game.model.GameStream;
import com.bigleagues.stream.ui.HostStreamActivity;
import com.bigleagues.stream.ui.ViewStreamActivity;

import java.util.ArrayList;
import java.util.List;

public class GameInfoActivity extends BaseAuthenticatedActivity {

    TextView headingText, teamsText, streamStatusText;
    EditText locationText, dateText, timeText;
    Spinner statusDrop;
    Button backButton, saveButton, deleteButton, startButton, cancelButton, hostStreamButton;
    RecyclerView streamRecyclerView;
    StreamAdapter streamAdapter;
    SessionManager sessionManager;

    GameService api;
    Game currGame;
    long gameID = -1;
    long leagueID = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_game_info);
        api = new GameService(this);
        sessionManager = new SessionManager(this);

        // Initializing UI components
        bindViews();

        // set the current game based on the id passed by the gamelist page
        gameID = getIntent().getLongExtra("GAME_ID", -1);
        leagueID = getIntent().getLongExtra("LEAGUE_ID", -1);
        if (gameID <= 0) {
            Toast.makeText(this, "Missing game context", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        api.getGame(gameID, new GameService.Callback<Game>(){
            @Override
            public void onSuccess(Game game) {
                locationText.setText(game.location);
                teamsText.setText("Team " + game.team1ID + " vs Team " + game.team2ID);
                dateText.setText(game.date);
                timeText.setText(game.time);
                statusDrop.setSelection(getStatusSelection(game.status));
                currGame = game;
                if (leagueID <= 0) {
                    leagueID = game.leagueID;
                }
            }
            @Override
            public void onError(int statusCode, String message) {
                Toast.makeText(GameInfoActivity.this, message, Toast.LENGTH_LONG).show();
                Log.d("Volley", "Error: " + message);
                currGame = null;
            }
        });

        setOnClickListeners();
        loadStreams();
    }

    private void bindViews(){
        headingText = findViewById(R.id.txt_gameinfo_header);
        teamsText = findViewById(R.id.txt_gameinfo_teams);
        locationText = findViewById(R.id.edt_gameinfo_location);
        dateText = findViewById(R.id.edt_gameinfo_date);
        timeText = findViewById(R.id.edt_gameinfo_time);
        statusDrop = findViewById(R.id.spn_gameinfo_status);
        backButton = findViewById(R.id.btn_gameinfo_back);
        saveButton = findViewById(R.id.btn_gameinfo_save);
        deleteButton = findViewById(R.id.btn_gameinfo_delete);
        startButton = findViewById(R.id.btn_gameinfo_start);
        cancelButton = findViewById(R.id.btn_gameinfo_cancel);
        hostStreamButton = findViewById(R.id.btn_gameinfo_host_stream);
        streamStatusText = findViewById(R.id.txt_gameinfo_stream_status);
        streamRecyclerView = findViewById(R.id.recycler_game_streams);
        streamRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        streamAdapter = new StreamAdapter(new ArrayList<>());
        streamRecyclerView.setAdapter(streamAdapter);
        applyPermissionVisibility();

        String[] states = {"SCHEDULED","IN_PROGRESS","COMPLETED","CANCELLED"};
        ArrayAdapter<String> stateAdapter =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_spinner_item,
                        states
                );
        stateAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        statusDrop.setAdapter(stateAdapter);
    }

    private int getStatusSelection(String status) {
        if ("IN_PROGRESS".equals(status)) return 1;
        if ("COMPLETED".equals(status)) return 2;
        if ("CANCELLED".equals(status)) return 3;
        return 0;
    }

    private void setOnClickListeners(){
        backButton.setOnClickListener(new View.OnClickListener(){
            @Override
            public void onClick(View view) {
                Intent intent = new Intent(GameInfoActivity.this, GamesActivity.class);
                intent.putExtra("LEAGUE_ID", leagueID);
                startActivity(intent);
            }
        });

        deleteButton.setOnClickListener(new View.OnClickListener(){
            @Override
            public void onClick(View view) {
                api.deleteGame(gameID, new GameService.Callback<Game>(){
                    @Override
                    public void onSuccess(Game data) {
                        Toast.makeText(GameInfoActivity.this, "Deleted", Toast.LENGTH_SHORT).show();
                    }
                    @Override
                    public void onError(int statusCode, String message) {
                        Toast.makeText(GameInfoActivity.this, "Failed to update: "+message, Toast.LENGTH_SHORT).show();
                    }
                });

                Intent intent = new Intent(GameInfoActivity.this, GamesActivity.class);
                intent.putExtra("LEAGUE_ID", leagueID);
                startActivity(intent);
            }
        });

        saveButton.setOnClickListener(new View.OnClickListener(){
            @Override
            public void onClick(View view) {
                Game g = new Game(
                        gameID, leagueID,
                        0,0,
                        locationText.getText().toString(),
                        dateText.getText().toString(),
                        timeText.getText().toString(),
                        statusDrop.getSelectedItem().toString(),
                        0
                );
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    api.updateGame(gameID, g, new GameService.Callback<Game>(){
                        @Override
                        public void onSuccess(Game data) {
                            Toast.makeText(GameInfoActivity.this, "Updated", Toast.LENGTH_SHORT).show();
                        }
                        @Override
                        public void onError(int statusCode, String message) {
                            Toast.makeText(GameInfoActivity.this, "Failed to update: "+message, Toast.LENGTH_SHORT).show();
                        }
                    });
                }

                Intent intent = new Intent(GameInfoActivity.this, GamesActivity.class);
                intent.putExtra("LEAGUE_ID", leagueID);
                startActivity(intent);
            }
        });

        cancelButton.setOnClickListener(new View.OnClickListener(){
            @Override
            public void onClick(View view) {
                Game g = new Game(
                        gameID, leagueID,
                        0,0,
                        locationText.getText().toString(),
                        dateText.getText().toString(),
                        timeText.getText().toString(),
                        "CANCELLED",
                        0
                );
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    api.updateGame(gameID, g, new GameService.Callback<Game>(){
                        @Override
                        public void onSuccess(Game data) {
                            Toast.makeText(GameInfoActivity.this, "Match Cancelled", Toast.LENGTH_SHORT).show();
                        }
                        @Override
                        public void onError(int statusCode, String message) {
                            Toast.makeText(GameInfoActivity.this, "Failed to cancel: "+message, Toast.LENGTH_SHORT).show();
                        }
                    });
                }

                Intent intent = new Intent(GameInfoActivity.this, GamesActivity.class);
                intent.putExtra("LEAGUE_ID", leagueID);
                startActivity(intent);
            }
        });

        startButton.setOnClickListener(new View.OnClickListener(){
            @Override
            public void onClick(View view) {
                Game g = new Game(
                        gameID, leagueID,
                        0,0,
                        locationText.getText().toString(),
                        dateText.getText().toString(),
                        timeText.getText().toString(),
                        "IN_PROGRESS",
                        0
                );
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    api.updateGame(gameID, g, new GameService.Callback<Game>(){
                        @Override
                        public void onSuccess(Game data) {
                            Toast.makeText(GameInfoActivity.this, "Match Started", Toast.LENGTH_SHORT).show();
                        }
                        @Override
                        public void onError(int statusCode, String message) {
                            Toast.makeText(GameInfoActivity.this, "Failed to start match: "+message, Toast.LENGTH_SHORT).show();
                        }
                    });
                }

                Intent intent = new Intent(GameInfoActivity.this, SubmitStatsActivity.class);
                intent.putExtra("LEAGUE_ID", leagueID);
                intent.putExtra("GAME_ID", gameID);
                startActivity(intent);
            }
        });

        hostStreamButton.setOnClickListener(v -> {
            if (leagueID <= 0 || gameID <= 0) {
                Toast.makeText(this, "Missing game context for stream", Toast.LENGTH_SHORT).show();
                return;
            }
            Intent intent = new Intent(GameInfoActivity.this, HostStreamActivity.class);
            intent.putExtra(HostStreamActivity.EXTRA_LEAGUE_ID, leagueID);
            intent.putExtra(HostStreamActivity.EXTRA_GAME_ID, gameID);
            startActivity(intent);
        });
    }

    private void applyPermissionVisibility() {
        int modifyGameVisibility = sessionManager.hasPermission(PermissionBits.Role.MODIFY_GAME) ? View.VISIBLE : View.GONE;
        startButton.setVisibility(modifyGameVisibility);
        cancelButton.setVisibility(modifyGameVisibility);
        saveButton.setVisibility(modifyGameVisibility);
        deleteButton.setVisibility(sessionManager.hasPermission(PermissionBits.Role.DELETE_GAME) ? View.VISIBLE : View.GONE);
        hostStreamButton.setVisibility(sessionManager.hasPermission(PermissionBits.Role.CREATE_STREAM) ? View.VISIBLE : View.GONE);
    }

    private void loadStreams() {
        streamStatusText.setText("Loading streams...");
        api.getGameStreams(gameID, new GameService.Callback<List<GameStream>>() {
            @Override
            public void onSuccess(List<GameStream> data) {
                streamAdapter.setStreams(data);
                if (data.isEmpty()) {
                    streamStatusText.setText("No streams for this game yet.");
                } else {
                    streamStatusText.setText(data.size() + " stream" + (data.size() == 1 ? "" : "s") + " available");
                }
            }

            @Override
            public void onError(int statusCode, String message) {
                streamAdapter.setStreams(new ArrayList<>());
                streamStatusText.setText("Unable to load streams.");
                Log.d("Volley", "Stream load error: " + message);
            }
        });
    }

    private class StreamAdapter extends RecyclerView.Adapter<StreamAdapter.StreamViewHolder> {
        private List<GameStream> streams;

        StreamAdapter(List<GameStream> streams) {
            this.streams = streams;
        }

        void setStreams(List<GameStream> streams) {
            this.streams = streams == null ? new ArrayList<>() : streams;
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public StreamViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_game_stream, parent, false);
            return new StreamViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull StreamViewHolder holder, int position) {
            GameStream stream = streams.get(position);
            holder.streamIdText.setText("Stream " + stream.streamId);
            holder.joinButton.setOnClickListener(v -> {
                if (leagueID <= 0 || stream.streamId == null || stream.streamId.isEmpty()) {
                    Toast.makeText(GameInfoActivity.this, "Missing stream context", Toast.LENGTH_SHORT).show();
                    return;
                }
                Intent intent = new Intent(GameInfoActivity.this, ViewStreamActivity.class);
                intent.putExtra(ViewStreamActivity.EXTRA_LEAGUE_ID, leagueID);
                intent.putExtra(ViewStreamActivity.EXTRA_STREAM_ID, stream.streamId);
                startActivity(intent);
            });
        }

        @Override
        public int getItemCount() {
            return streams.size();
        }

        class StreamViewHolder extends RecyclerView.ViewHolder {
            TextView streamIdText;
            Button joinButton;

            StreamViewHolder(@NonNull View itemView) {
                super(itemView);
                streamIdText = itemView.findViewById(R.id.txt_stream_id);
                joinButton = itemView.findViewById(R.id.btn_stream_join);
            }
        }
    }
}


