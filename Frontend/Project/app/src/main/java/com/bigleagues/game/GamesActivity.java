package com.bigleagues.game;

import androidx.appcompat.app.AppCompatActivity;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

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
//    private static final String GET_GAMES_ARRAY = "http://coms-3090-020.class.las.iastate.edu:8080/games";
    private static final String GET_GAMES_ARRAY = "http://10.0.2.2:3000/games";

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
                startActivity(new Intent(GamesActivity.this, CreateGameActivity.class));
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

            seeMoreButton.setText("See More");
            seeMoreButton.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    startActivity(new Intent(GamesActivity.this, GameInfoActivity.class));
                }
            });

            JSONObject json;
            try {
                json = games.getJSONObject(i);

                idTextView.setText(Long.toString(json.getLong("gameID")));

                String team1ID = ""+json.getLong("team1ID");
                String team2ID = ""+json.getLong("team2ID");
                teamsTextView.setText("Team#"+team1ID+" vs "+"Team#"+team2ID);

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
                GET_GAMES_ARRAY, // API URL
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
            public Map<String, String> getHeaders() {
                // Headers for the request (if needed)
                Map<String, String> headers = new HashMap<>();
                // Example headers (uncomment if needed)
                // headers.put("Authorization", "Bearer YOUR_ACCESS_TOKEN");
                // headers.put("Content-Type", "application/json");
                return headers;
            }

            @Override
            protected Map<String, String> getParams() {
                // Parameters for the request (if needed)
                Map<String, String> params = new HashMap<>();
                // Example parameters (uncomment if needed)
                // params.put("param1", "value1");
                // params.put("param2", "value2");
                return params;
            }
        };

        // Adding request to the Volley request queue
        VolleySingleton.getInstance(getApplicationContext()).addToRequestQueue(jsonArrReq);
    }
}
