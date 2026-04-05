package com.bigleagues.game.ui;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.bigleagues.R;
import com.bigleagues.game.adapter.GameAdapter;
import com.bigleagues.game.api.GameService;
import com.bigleagues.game.model.Game;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.List;

public class GamesActivity extends AppCompatActivity {
    // UI components
    private Button btnCreateGame;
    private LinearLayout gameListLayout;
    private TextView gameListHeader;
    RecyclerView recyclerView;

    GameService api = new GameService(this);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_games);

        // Initializing UI components
        bindViews();

        setOnClickListeners();

        long leagueID = getIntent().getLongExtra("LEAGUE_ID", 0);
        api.getGameArray(leagueID, new GameService.Callback<List<Game>>(){
            @Override
            public void onSuccess(List<Game> data) {
                gameListHeader.setText("Showing "+data.size()+" games");

                recyclerView.setLayoutManager(new LinearLayoutManager(GamesActivity.this));
                GameAdapter adapter = new GameAdapter(GamesActivity.this, data);
                recyclerView.setAdapter(adapter);

                if(data.size() <= 0){
                    TextView newTV = new TextView(GamesActivity.this);
                    newTV.setText("No games found :(");
                    gameListLayout.addView(newTV);
                }
            }
            @Override
            public void onError(int statusCode, String message) {
                Toast.makeText(GamesActivity.this, "Failed to GET: "+message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void bindViews(){
        btnCreateGame = findViewById(R.id.btnCreateGame);
        gameListHeader = findViewById(R.id.game_list_header);
        recyclerView = findViewById(R.id.recyclerViewGames);
    }

    private void setOnClickListeners(){
        btnCreateGame.setOnClickListener(new View.OnClickListener(){
            @Override
            public void onClick(View view) {
                Intent intent = new Intent(GamesActivity.this, CreateGameActivity.class);
                intent.putExtra("LEAGUE_ID", getIntent().getLongExtra("LEAGUE_ID", 0));
                startActivity(intent);
            }
        });
    }
}
