package com.bigleagues.game.ui;

import androidx.appcompat.app.AppCompatActivity;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.android.volley.AuthFailureError;
import com.android.volley.Request;
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.JsonArrayRequest;
import com.bigleagues.R;
import com.bigleagues.data.VolleySingleton;
import com.bigleagues.game.api.GameAPI;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

public class GamesActivity extends AppCompatActivity {
    // UI components
    private Button btnCreateGame;
    private LinearLayout gameListLayout;
    private TextView gameListHeader;

    GameAPI api = new GameAPI(this);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_games);

        // Initializing UI components
        btnCreateGame = findViewById(R.id.btnCreateGame);
        gameListLayout = findViewById(R.id.game_list);
        gameListHeader = findViewById(R.id.game_list_header);

        btnCreateGame.setOnClickListener(new View.OnClickListener(){
            @Override
            public void onClick(View view) {
                Intent intent = new Intent(GamesActivity.this, CreateGameActivity.class);
                intent.putExtra("LEAGUE_ID", getIntent().getLongExtra("LEAGUE_ID", 0));
                startActivity(intent);
            }
        });

        long leagueID = getIntent().getLongExtra("LEAGUE_ID", 0);
        api.getGameArray(leagueID, new GameAPI.Callback<JSONArray>(){
            @Override
            public void onSuccess(JSONArray data) {
                gameListHeader.setText("Showing "+data.length()+" games");

                if(data.length() <= 0){
                    TextView newTV = new TextView(GamesActivity.this);
                    newTV.setText("No games found :(");
                    gameListLayout.addView(newTV);
                } else {
                    displayListOfGames(data);
                }
            }

            @Override
            public void onError(int statusCode, String message) {
                Toast.makeText(GamesActivity.this, "Failed to GET: "+message, Toast.LENGTH_SHORT).show();
            }
        });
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
}
