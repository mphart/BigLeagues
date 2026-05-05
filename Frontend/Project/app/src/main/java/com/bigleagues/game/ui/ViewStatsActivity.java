package com.bigleagues.game.ui;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.bigleagues.base.BaseAuthenticatedActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bigleagues.R;
import com.bigleagues.data.PermissionBits;
import com.bigleagues.data.SessionManager;
import com.bigleagues.game.adapter.GameAdapter;
import com.bigleagues.game.adapter.GameStatsAdapter;
import com.bigleagues.game.api.GameService;
import com.bigleagues.game.api.GameStatsService;
import com.bigleagues.game.model.Game;
import com.bigleagues.game.model.GameStat;

import java.util.ArrayList;
import java.util.List;

public class ViewStatsActivity extends BaseAuthenticatedActivity {

    RecyclerView statsContainer;
    Button backButton;
    Button deleteButton;

    GameService gameService;
    GameStatsService statsService;
    List<GameStat> gameStats;

    long leagueID;
    long gameID;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_view_stats);

        leagueID = getIntent().getLongExtra("LEAGUE_ID", -1);
        gameID = getIntent().getLongExtra("GAME_ID", -1);
        gameStats = new ArrayList<GameStat>();

        // Initializing UI components
        bindViews();

        setOnClickListeners();

        gameService = new GameService(this);
        statsService = new GameStatsService(this);
        statsService.getGameStats(gameID, new GameStatsService.Callback<List<GameStat>>(){
            @Override
            public void onSuccess(List<GameStat> data) {
                gameStats = data;

                Log.d("ViewStatsActivity", "Statlist: "+ data.toString());

                statsContainer.setLayoutManager(new LinearLayoutManager(ViewStatsActivity.this));
                GameStatsAdapter adapter = new GameStatsAdapter(ViewStatsActivity.this, data);
                statsContainer.setAdapter(adapter);
            }
            @Override
            public void onError(int statusCode, String message) {
                Toast.makeText(ViewStatsActivity.this, "Failed to GET: "+message, Toast.LENGTH_SHORT).show();
                Intent intent = new Intent(ViewStatsActivity.this, GamesActivity.class);
                intent.putExtra("LEAGUE_ID", leagueID);
                startActivity(intent);
            }
        });
    }

    private void bindViews(){
        statsContainer = findViewById(R.id.recyclerViewStats);
        backButton = findViewById(R.id.btnViewGameStatsBack);
        deleteButton = findViewById(R.id.btnViewGameStatsDelete);
        deleteButton.setVisibility(new SessionManager(this).hasPermission(PermissionBits.Role.DELETE_GAME) ? View.VISIBLE : View.GONE);
    }

    private void setOnClickListeners(){
        backButton.setOnClickListener(new View.OnClickListener(){
            @Override
            public void onClick(View view) {
                Intent intent = new Intent(ViewStatsActivity.this, GamesActivity.class);
                intent.putExtra("LEAGUE_ID", leagueID);
                startActivity(intent);
            }
        });

        deleteButton.setOnClickListener(v -> {
            gameService.deleteGame(gameID, new GameService.Callback<Game>(){
                @Override
                public void onSuccess(Game data) {
                    Toast.makeText(ViewStatsActivity.this, "Deleted", Toast.LENGTH_SHORT).show();
                }
                @Override
                public void onError(int statusCode, String message) {
                    Toast.makeText(ViewStatsActivity.this, "Failed to DELETE: "+message, Toast.LENGTH_SHORT).show();
                }
            });

            Intent intent = new Intent(ViewStatsActivity.this, GamesActivity.class);
            intent.putExtra("LEAGUE_ID", leagueID);
            startActivity(intent);
        });
    }
}

