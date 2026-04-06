package com.bigleagues.game.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bigleagues.R;
import com.bigleagues.game.adapter.GameAdapter;
import com.bigleagues.game.adapter.GameStatsAdapter;
import com.bigleagues.game.api.GameService;
import com.bigleagues.game.api.GameStatsService;
import com.bigleagues.game.model.Game;
import com.bigleagues.game.model.GameStat;

import java.util.List;

public class SubmitStatsActivity extends AppCompatActivity {

    TextView headingText;
    Button addButton, submitButton, backButton;
    RecyclerView statContainer;

    GameStatsService statService = new GameStatsService(this);

    List<GameStat> statsList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_submit_stats);

        // Initializing UI components
        bindViews();

        setOnClickListeners();

        long gameID = getIntent().getLongExtra("GAME_ID", 0);
    }

    private void bindViews(){
        headingText = findViewById(R.id.textSubmitGameStatsHeader);
        addButton = findViewById(R.id.btnSubmitGameStatsAdd);
        submitButton = findViewById(R.id.btnSubmitGameStatsSubmit);
        backButton = findViewById(R.id.btnSubmitGameStatsBack);
        statContainer = findViewById(R.id.recyclerSubmitStats);

        statContainer.setLayoutManager(new LinearLayoutManager(SubmitStatsActivity.this));
        GameStatsAdapter adapter = new GameStatsAdapter(SubmitStatsActivity.this, statsList);
        statContainer.setAdapter(adapter);
    }

    private void setOnClickListeners(){
        long gameID = getIntent().getLongExtra("GAME_ID", -1);
        long leagueID = getIntent().getLongExtra("LEAGUE_ID", -1);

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

                    }
                });

                Intent intent = new Intent(SubmitStatsActivity.this, GamesActivity.class);
                intent.putExtra("LEAGUE_ID", leagueID);
                startActivity(intent);
            }
        });

        addButton.setOnClickListener(new View.OnClickListener(){
            @Override
            public void onClick(View view) {
                statsList.add(new GameStat(
                     -1,
                    gameID,
                    -1,
                    "team1Score",
                    12
                ));

                Intent intent = new Intent(SubmitStatsActivity.this, GamesActivity.class);
                intent.putExtra("LEAGUE_ID", leagueID);
                startActivity(intent);
            }
        });


    }
}
