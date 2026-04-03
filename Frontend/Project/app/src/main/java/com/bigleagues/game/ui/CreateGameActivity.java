package com.bigleagues.game.ui;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.android.volley.AuthFailureError;
import com.android.volley.Request;
import com.android.volley.toolbox.JsonObjectRequest;
import com.bigleagues.R;
import com.bigleagues.data.VolleySingleton;
import com.bigleagues.game.api.GameAPI;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

public class CreateGameActivity extends AppCompatActivity {

    EditText team1IDText, team2IDText, locationText, dateText, timeText;
    Button submitBtn, cancelBtn;

    private GameAPI api = new GameAPI(this);

    private static final String GAMES_POST_URL = "http://coms-3090-020.class.las.iastate.edu:8080/games";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_game);

        bindViews();

        setClickListeners();
    }

    private void postNewGame(){
        Log.d("Create Game Activity","Sending POST new game request");
        JSONObject body = new JSONObject();
        try {
            String team1 = team1IDText.getText().toString().trim();
            String team2 = team2IDText.getText().toString().trim();
            String location = locationText.getText().toString().trim();
            String date = dateText.getText().toString().trim();
            String time = timeText.getText().toString().trim();
            String leagueID = ""+getIntent().getLongExtra("LEAGUE_ID", 0);
            body.put("leagueID", leagueID);
            body.put("team1ID", team1);
            body.put("team2ID", team2);
            body.put("location", location);
            body.put("time", date+"T"+time+":00.000Z");
        } catch (JSONException e) {
            e.printStackTrace();
            return;
        }

        JsonObjectRequest req = new JsonObjectRequest(
                Request.Method.POST,
                GAMES_POST_URL,
                body,
                response -> {
                    Toast.makeText(this, "Match Created", Toast.LENGTH_SHORT).show();
                    Log.d("VOLLEY_SUCCESS", response.toString());
                },
                error -> {

                    if (error.networkResponse != null) {

                        int statusCode = error.networkResponse.statusCode;
                        Log.e("VOLLEY_ERROR", "Status Code: " + statusCode);

                        if (error.networkResponse.data != null) {
                            String responseBody = new String(error.networkResponse.data);
                            Log.e("VOLLEY_ERROR", "Response Body: " + responseBody);
                        }

                    } else {
                        Log.e("VOLLEY_ERROR", "Network error: " + error.toString());
                    }
                })
        {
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

    private boolean validateForm(){
        return true;
    }

    private void bindViews(){
        team1IDText = findViewById(R.id.team1ID_edt);
        team2IDText = findViewById(R.id.team2ID_edt);
        locationText = findViewById(R.id.location_edt);
        dateText = findViewById(R.id.date_edt);
        timeText = findViewById(R.id.time_edt);
        submitBtn = findViewById(R.id.btn_submit);
        cancelBtn = findViewById(R.id.btn_cancel);
    }

    private void setClickListeners(){
        cancelBtn.setOnClickListener(new View.OnClickListener(){
            @Override
            public void onClick(View view) {
                Intent intent = new Intent(CreateGameActivity.this, GamesActivity.class);
                intent.putExtra("LEAGUE_ID", getIntent().getLongExtra("LEAGUE_ID", 0));
                startActivity(intent);
            }
        });

        submitBtn.setOnClickListener(new View.OnClickListener(){
            @Override
            public void onClick(View view) {
                if(validateForm()){
                    postNewGame();
                    Intent intent = new Intent(CreateGameActivity.this, GamesActivity.class);
                    intent.putExtra("LEAGUE_ID", getIntent().getLongExtra("LEAGUE_ID", 0));
                    startActivity(intent);
                }
            }
        });
    }
}



