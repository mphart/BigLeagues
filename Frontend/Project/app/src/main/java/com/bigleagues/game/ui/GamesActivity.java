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

import com.android.volley.AuthFailureError;
import com.android.volley.Request;
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.JsonArrayRequest;
import com.bigleagues.R;
import com.bigleagues.data.VolleySingleton;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

public class GamesActivity extends AppCompatActivity {

    /*
    This activity lists all the games in the selected league
     */

    // UI components
    private Button btnCreateGame;
    private LinearLayout gameListLayout;
    private TextView gameListHeader;

    // API URL for fetching JSON data
    private static final String GET_GAMES_ARRAY = "http://coms-3090-020.class.las.iastate.edu:8080/games/league/";
//    private static final String GET_GAMES_ARRAY = "http://10.0.2.2:3000/games";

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

        getListOfGames();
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

    /**
     * Makes a JSON array request using Volley library
     */
    private void getListOfGames() {
        Context context = this;
        // Creating a new JSON array request
        JsonArrayRequest jsonArrReq = new JsonArrayRequest(
                Request.Method.GET, // HTTP method (GET request)
                GET_GAMES_ARRAY.concat(""+getIntent().getLongExtra("LEAGUE_ID", 0)), // API URL
                null, // Request body
                new Response.Listener<JSONArray>() {
                    @Override
                    public void onResponse(JSONArray response) {
                        // Log the response for debugging purposes
                        Log.d("Volley Response", response.toString());
                        gameListHeader.setText("Showing "+response.length()+" games");

                        if(response.length() <= 0){
                            TextView newTV = new TextView(context);
                            newTV.setText("No games found :(");
                            gameListLayout.addView(newTV);
                        } else {
                            displayListOfGames(response);
                        }
                    }
                },
                new Response.ErrorListener() {
                    @Override
                    public void onErrorResponse(VolleyError error) {
                        // Log the error details
                        Log.e("Volley Error", error.toString());
                    }
                }) {
            @Override
            public Map<String, String> getHeaders() throws AuthFailureError {
                // Define headers if needed
                HashMap<String, String> headers = new HashMap<>();

                SharedPreferences prefs = getSharedPreferences("app", MODE_PRIVATE);
                String token = prefs.getString("token", "abcd");
                headers.put("Authorization", "Bearer ".concat(token));

                headers.put("Content-Type", "application/json");
                return headers;
            }
        };

        // Adding request to the Volley request queue
        VolleySingleton.getInstance(getApplicationContext()).addToRequestQueue(jsonArrReq);
    }
}
