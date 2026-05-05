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
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bigleagues.R;
import com.bigleagues.bet.ui.PlaceBetActivity;
import com.bigleagues.game.api.GameService;
import com.bigleagues.game.model.Game;
import com.bigleagues.game.model.GameStream;
import com.bigleagues.stream.ui.HostStreamActivity;
import com.bigleagues.stream.ui.ViewStreamActivity;

import java.util.ArrayList;
import java.util.List;

public class GameInfoActivity extends AppCompatActivity {

    TextView headingText, teamsText;
    EditText locationText, dateText, timeText;
    Spinner statusDrop;
    Button backButton, saveButton, deleteButton, startButton, cancelButton, createStreamButton, bettingButton;

    View streamsSection;
    View bettingSection;
    RecyclerView streamsRecycler;

    GameService api;
    Game currGame;

    private final ArrayList<GameStream> gameStreams = new ArrayList<>();
    private GameStreamsAdapter streamsAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_game_info);
        api = new GameService(this);

        // Initializing UI components
        bindViews();

        // set the current game based on the id passed by the gamelist page
        long gameID = getIntent().getLongExtra("GAME_ID", -1);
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
                updateStreamsSectionVisibility();
                updateBettingSectionVisibility();
                if ("IN_PROGRESS".equals(game.status)) {
                    fetchGameStreams(game.id);
                } else {
                    gameStreams.clear();
                    streamsAdapter.notifyDataSetChanged();
                }
            }
            @Override
            public void onError(int statusCode, String message) {
                Toast.makeText(GameInfoActivity.this, message, Toast.LENGTH_LONG).show();
                Log.d("Volley", "Error: " + message);
                currGame = null;
                gameStreams.clear();
                streamsAdapter.notifyDataSetChanged();
                updateStreamsSectionVisibility();
                updateBettingSectionVisibility();
            }
        });

        setOnClickListeners();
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
        createStreamButton = findViewById(R.id.btn_gameinfo_create_stream);
        bettingSection = findViewById(R.id.layout_game_betting_section);
        bettingButton = findViewById(R.id.btn_gameinfo_betting);

        String[] states = {"SCHEDULED","IN_PROGRESS","COMPLETED","CANCELLED"};
        ArrayAdapter<String> stateAdapter =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_spinner_item,
                        states
                );
        stateAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        statusDrop.setAdapter(stateAdapter);

        streamsSection = findViewById(R.id.layout_game_streams_section);
        streamsRecycler = findViewById(R.id.recycler_game_streams);
        streamsRecycler.setLayoutManager(new LinearLayoutManager(this));
        streamsAdapter = new GameStreamsAdapter(this, gameStreams);
        streamsRecycler.setAdapter(streamsAdapter);
    }

    private void fetchGameStreams(long gameId) {
        api.getGameStreams(gameId, new GameService.Callback<List<GameStream>>() {
            @Override
            public void onSuccess(List<GameStream> data) {
                gameStreams.clear();
                gameStreams.addAll(data);
                streamsAdapter.notifyDataSetChanged();
            }

            @Override
            public void onError(int statusCode, String message) {
                Toast.makeText(GameInfoActivity.this, message, Toast.LENGTH_SHORT).show();
                gameStreams.clear();
                streamsAdapter.notifyDataSetChanged();
            }
        });
    }

    private void updateStreamsSectionVisibility() {
        boolean show = currGame != null && "IN_PROGRESS".equals(currGame.status);
        streamsSection.setVisibility(show ? View.VISIBLE : View.GONE);
    }

    private void updateBettingSectionVisibility() {
        boolean show = currGame != null && "SCHEDULED".equals(currGame.status);
        bettingSection.setVisibility(show ? View.VISIBLE : View.GONE);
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
                intent.putExtra("LEAGUE_ID", getIntent().getLongExtra("LEAGUE_ID", -1));
                startActivity(intent);
            }
        });

        createStreamButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                long leagueId = currGame != null
                        ? currGame.leagueID
                        : getIntent().getLongExtra("LEAGUE_ID", -1);
                long gameId = getIntent().getLongExtra("GAME_ID", -1);
                Intent intent = new Intent(GameInfoActivity.this, HostStreamActivity.class);
                intent.putExtra(HostStreamActivity.EXTRA_LEAGUE_ID, leagueId);
                intent.putExtra(HostStreamActivity.EXTRA_GAME_ID, gameId);
                startActivity(intent);
            }
        });

        bettingButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (currGame == null) {
                    return;
                }
                Intent intent = new Intent(GameInfoActivity.this, PlaceBetActivity.class);
                intent.putExtra(PlaceBetActivity.EXTRA_GAME_ID, currGame.id);
                intent.putExtra(PlaceBetActivity.EXTRA_TEAM1_ID, currGame.team1ID);
                intent.putExtra(PlaceBetActivity.EXTRA_TEAM2_ID, currGame.team2ID);
                startActivity(intent);
            }
        });

        deleteButton.setOnClickListener(new View.OnClickListener(){
            @Override
            public void onClick(View view) {
                long gameID = getIntent().getLongExtra("GAME_ID", -1);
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
                intent.putExtra("LEAGUE_ID", getIntent().getLongExtra("LEAGUE_ID", -1));
                startActivity(intent);
            }
        });

        saveButton.setOnClickListener(new View.OnClickListener(){
            @Override
            public void onClick(View view) {
                long gameID = getIntent().getLongExtra("GAME_ID", -1);
                long leagueID = getIntent().getLongExtra("LEAGUE_ID", -1);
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
                intent.putExtra("LEAGUE_ID", getIntent().getLongExtra("LEAGUE_ID", -1));
                startActivity(intent);
            }
        });

        cancelButton.setOnClickListener(new View.OnClickListener(){
            @Override
            public void onClick(View view) {
                long gameID = getIntent().getLongExtra("GAME_ID", -1);
                long leagueID = getIntent().getLongExtra("LEAGUE_ID", -1);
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
                intent.putExtra("LEAGUE_ID", getIntent().getLongExtra("LEAGUE_ID", -1));
                startActivity(intent);
            }
        });

        startButton.setOnClickListener(new View.OnClickListener(){
            @Override
            public void onClick(View view) {
                long gameID = getIntent().getLongExtra("GAME_ID", -1);
                long leagueID = getIntent().getLongExtra("LEAGUE_ID", -1);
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
                intent.putExtra("LEAGUE_ID", getIntent().getLongExtra("LEAGUE_ID", -1));
                intent.putExtra("GAME_ID", getIntent().getLongExtra("GAME_ID", -1));
                startActivity(intent);
            }
        });
    }

    private static class GameStreamsAdapter extends RecyclerView.Adapter<GameStreamsAdapter.Holder> {

        private final GameInfoActivity activity;
        private final List<GameStream> streams;

        GameStreamsAdapter(GameInfoActivity activity, List<GameStream> streams) {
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
                public void onClick(View v) {
                    long leagueId = activity.currGame != null
                            ? activity.currGame.leagueID
                            : activity.getIntent().getLongExtra("LEAGUE_ID", -1);
                    Intent intent = new Intent(activity, ViewStreamActivity.class);
                    intent.putExtra(ViewStreamActivity.EXTRA_LEAGUE_ID, leagueId);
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

}

