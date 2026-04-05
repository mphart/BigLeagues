package com.bigleagues.game.ui;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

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

                if(data.size() <= 0){
                    TextView newTV = new TextView(GamesActivity.this);
                    newTV.setText("No games found :(");
                    gameListLayout.addView(newTV);
                } else {
                    addListOfGames(data);
                }
            }
            @Override
            public void onError(int statusCode, String message) {
                Toast.makeText(GamesActivity.this, "Failed to GET: "+message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void addListOfGames(List<Game> games){

    }

    private void displayListOfGames(JSONArray games){
        for(int i = 0; i < games.length(); i++){
            LinearLayout matchLayout = new LinearLayout(this);
            TextView idTextView = new TextView(this);
            TextView teamsTextView = new TextView(this);
            TextView statusTextView = new TextView(this);
            Button seeMoreButton = new Button(this);

            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, // Width
                    LinearLayout.LayoutParams.WRAP_CONTENT  // Height
            );
            params.setMargins(80,10,80,10);
            params.weight = 1f;
            matchLayout.setLayoutParams(params);

            JSONObject json;
            try {
                json = games.getJSONObject(i);

                idTextView.setText(Long.toString(json.getLong("id")));

                String team1ID = ""+json.getLong("team1ID");
                String team2ID = ""+json.getLong("team2ID");
                teamsTextView.setText("Team#"+team1ID+" vs "+"Team#"+team2ID);

                seeMoreButton.setText("See More");
                seeMoreButton.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View view) {
                        Intent intent = new Intent(GamesActivity.this, GameInfoActivity.class);
                        intent.putExtra("LEAGUE_ID", getIntent().getLongExtra("LEAGUE_ID", 0));
                        try {
                            intent.putExtra("GAME_ID", json.getLong("id"));
                        } catch (JSONException e) {
                            throw new RuntimeException(e);
                        }
                        startActivity(intent);
                    }
                });

                statusTextView.setText(json.getString("status"));
            } catch (JSONException e) {
                throw new RuntimeException(e);
            }

            matchLayout.addView(idTextView);
            matchLayout.addView(teamsTextView);
            matchLayout.addView(statusTextView);
            matchLayout.addView(seeMoreButton);
            gameListLayout.addView(matchLayout);
        }
    }

    private void bindViews(){
        btnCreateGame = findViewById(R.id.btnCreateGame);
//        gameListLayout = findViewById(R.id.game_list);
        gameListHeader = findViewById(R.id.game_list_header);

        recyclerView = findViewById(R.id.recyclerViewGames);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        List<Game> games = null;
        GameAdapter adapter = new GameAdapter(games);
        recyclerView.setAdapter(adapter);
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
