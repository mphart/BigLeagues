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

import com.bigleagues.base.BaseAuthenticatedActivity;

import com.bigleagues.R;
import com.bigleagues.bet.ui.PlaceBetActivity;
import com.bigleagues.game.api.GameService;
import com.bigleagues.game.model.Game;
import com.bigleagues.game.model.GameStream;
import com.bigleagues.stream.ui.HostStreamActivity;
import com.bigleagues.stream.ui.ViewStreamActivity;

public class GameInfoActivity extends BaseAuthenticatedActivity {

    TextView headingText, teamsText;
    EditText locationText, dateText, timeText;
    Spinner statusDrop;
    Button backButton, saveButton, deleteButton, startButton, cancelButton, createStreamButton, bettingButton;

    View streamsSection;
    View bettingSection;
    RecyclerView streamsRecycler;

    GameService api;
    Game currGame;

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
            }
            @Override
            public void onError(int statusCode, String message) {
                Toast.makeText(GameInfoActivity.this, message, Toast.LENGTH_LONG).show();
                Log.d("Volley", "Error: " + message);
                currGame = null;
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
}


