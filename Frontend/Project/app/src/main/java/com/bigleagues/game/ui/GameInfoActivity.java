package com.bigleagues.game.ui;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.android.volley.AuthFailureError;
import com.android.volley.Request;
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.JsonObjectRequest;
import com.bigleagues.R;
import com.bigleagues.data.VolleySingleton;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

public class GameInfoActivity extends AppCompatActivity {

    TextView headingText, teamsText;
    EditText locationText, dateText, timeText;

    Spinner statusDrop;
    Button backButton, saveButton, deleteButton;

    JSONObject game = null;
    private static final String GET_GAME_URL = "http://coms-3090-020.class.las.iastate.edu:8080/games/";
    private static final String UPDATE_GAME_URL = "http://coms-3090-020.class.las.iastate.edu:8080/games/";
    private static final String DELETE_GAME_URL = "http://coms-3090-020.class.las.iastate.edu:8080/games/";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_game_info);

        // Initializing UI components
        bindViews();

        String[] states = {"IN_PROGRESS","COMPLETED","SCHEDULED"};
        ArrayAdapter<String> stateAdapter =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_spinner_item,
                        states
                );
        stateAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        statusDrop.setAdapter(stateAdapter);

        // set the current game based on the id passed by the gamelist page
        getGameById(getIntent().getLongExtra("GAME_ID", 0));

        setOnClickListeners();

    }

    private void getGameById(long id){
        JsonObjectRequest req = new JsonObjectRequest(
                Request.Method.GET,
                GET_GAME_URL.concat(""+id),
                null,
                new Response.Listener<JSONObject>() {
                    @Override
                    public void onResponse(JSONObject response) {
                        // Log the response for debugging purposes
                        Log.d("Volley Response", response.toString());

                        game = response;
                        if(game != null){
                            try{
                                locationText.setText(game.getString("location"));
                                String isodatetime = game.getString("time");
                                teamsText.setText("Team " + game.optLong("team1ID", -1L) + " vs Team " + game.optLong("team2ID", -1L));
                                dateText.setText(isodatetime.split("T")[0]);
                                timeText.setText(isodatetime.split("T")[1].substring(0,5));
                                statusDrop.setSelection(2); // TODO
                            } catch(JSONException e){
                                System.err.println(e);
                            }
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
        VolleySingleton.getInstance(getApplicationContext()).addToRequestQueue(req);;
    }

    private void updateGameById(long id){
        JSONObject body = new JSONObject();
        try{
           body.put("status", statusDrop.getSelectedItem().toString());
           body.put("location", locationText.getText().toString());
           body.put("time", dateText.getText()+"T"+timeText.getText()+":00Z");
        } catch(JSONException e){
            System.err.println(e);
        }

        JsonObjectRequest req = new JsonObjectRequest(
                Request.Method.PUT,
                UPDATE_GAME_URL.concat(""+id),
                body,
                new Response.Listener<JSONObject>() {
                    @Override
                    public void onResponse(JSONObject response) {
                        // Log the response for debugging purposes
                        Log.d("Volley Response", response.toString());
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
        VolleySingleton.getInstance(getApplicationContext()).addToRequestQueue(req);
    }

    private void deleteGameById(long id){
        Context ctx = this;
        JsonObjectRequest req = new JsonObjectRequest(
                Request.Method.DELETE,
                DELETE_GAME_URL.concat(""+id),
                null,
                new Response.Listener<JSONObject>() {
                    @Override
                    public void onResponse(JSONObject response) {
                        // Log the response for debugging purposes
                        Log.d("Volley Response", response.toString());

                        Toast.makeText(ctx, "Deleted", Toast.LENGTH_SHORT).show();
                    }
                },
                new Response.ErrorListener() {
                    @Override
                    public void onErrorResponse(VolleyError error) {
                        // Log the error details
                        Log.e("Volley Error", error.toString());

                        Toast.makeText(ctx, "Failed to delete", Toast.LENGTH_SHORT).show();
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
        VolleySingleton.getInstance(getApplicationContext()).addToRequestQueue(req);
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
                deleteGameById(getIntent().getLongExtra("GAME_ID", -1));

                Intent intent = new Intent(GameInfoActivity.this, GamesActivity.class);
                intent.putExtra("LEAGUE_ID", getIntent().getLongExtra("LEAGUE_ID", -1));
                startActivity(intent);
            }
        });

        saveButton.setOnClickListener(new View.OnClickListener(){
            @Override
            public void onClick(View view) {
                updateGameById(getIntent().getLongExtra("GAME_ID", -1));

                Intent intent = new Intent(GameInfoActivity.this, GamesActivity.class);
                intent.putExtra("LEAGUE_ID", getIntent().getLongExtra("LEAGUE_ID", -1));
                startActivity(intent);
            }
        });
    }

}
