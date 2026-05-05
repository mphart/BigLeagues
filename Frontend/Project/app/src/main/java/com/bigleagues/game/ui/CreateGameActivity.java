package com.bigleagues.game.ui;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.RequiresApi;
import com.bigleagues.base.BaseAuthenticatedActivity;

import com.bigleagues.R;
import com.bigleagues.game.api.GameService;
import com.bigleagues.game.model.Game;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

public class CreateGameActivity extends BaseAuthenticatedActivity {

    EditText team1IDText, team2IDText, locationText, dateText, timeText;
    Button submitBtn, cancelBtn;

    private GameService api;
    private long validatedTeam1Id = -1;
    private long validatedTeam2Id = -1;
    private String validatedLocation = "";
    private String validatedDate = "";
    private String validatedTime = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_game);
        api = new GameService(this);

        long leagueID = getIntent().getLongExtra("LEAGUE_ID", -1);
        if (leagueID <= 0) {
            Toast.makeText(this, "Missing league context for game creation", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        bindViews();

        setClickListeners();
    }

    private boolean validateForm(){
        String team1 = team1IDText.getText().toString().trim();
        String team2 = team2IDText.getText().toString().trim();
        String location = locationText.getText().toString().trim();
        String date = dateText.getText().toString().trim();
        String time = timeText.getText().toString().trim();

        if (TextUtils.isEmpty(team1) || TextUtils.isEmpty(team2) ||
                TextUtils.isEmpty(location) || TextUtils.isEmpty(date) || TextUtils.isEmpty(time)) {
            Toast.makeText(this, "All fields are required", Toast.LENGTH_SHORT).show();
            return false;
        }

        try {
            validatedTeam1Id = Long.parseLong(team1);
            validatedTeam2Id = Long.parseLong(team2);
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Team IDs must be numbers", Toast.LENGTH_SHORT).show();
            return false;
        }

        if (validatedTeam1Id <= 0 || validatedTeam2Id <= 0) {
            Toast.makeText(this, "Team IDs must be greater than 0", Toast.LENGTH_SHORT).show();
            return false;
        }

        if (validatedTeam1Id == validatedTeam2Id) {
            Toast.makeText(this, "Team 1 and Team 2 must be different", Toast.LENGTH_SHORT).show();
            return false;
        }

        // TODO  this code requires a later version of the SDK. Need to replace with older version
//        try {
//            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
//                LocalDate.parse(date, DateTimeFormatter.ISO_LOCAL_DATE);
//            } else {
//
//            }
//        } catch (DateTimeParseException e) {
//            Toast.makeText(this, "Date must be YYYY-MM-DD", Toast.LENGTH_SHORT).show();
//            return false;
//        }
//
//        try {
//            DateTimeFormatter parser = DateTimeFormatter.ofPattern("H:mm");
//            LocalTime parsed = LocalTime.parse(time, parser);
//            validatedTime = String.format("%02d:%02d", parsed.getHour(), parsed.getMinute());
//        } catch (DateTimeParseException e) {
//            Toast.makeText(this, "Time must be HH:mm (e.g. 08:00)", Toast.LENGTH_SHORT).show();
//            return false;
//        }

        validatedLocation = location;
        validatedDate = date;
        validatedTime = time;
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
        long leagueID = getIntent().getLongExtra("LEAGUE_ID", -1);

        cancelBtn.setOnClickListener(new View.OnClickListener(){
            @Override
            public void onClick(View view) {
                Intent intent = new Intent(CreateGameActivity.this, GamesActivity.class);
                intent.putExtra("LEAGUE_ID", leagueID);
                startActivity(intent);
            }
        });

        submitBtn.setOnClickListener(new View.OnClickListener(){

            @Override
            public void onClick(View view) {
                if(validateForm()){
                    Game g = new Game(
                            -1, // we don't know this yet
                            leagueID,
                            validatedTeam1Id,
                            validatedTeam2Id,
                            validatedLocation,
                            validatedDate,
                            validatedTime,
                            "SCHEDULED",
                            0
                    );
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        api.createGame(leagueID, g, new GameService.Callback<Long>() {
                            @Override
                            public void onSuccess(Long data) {
                                Toast.makeText(CreateGameActivity.this, "Match Created", Toast.LENGTH_SHORT).show();

                                Intent intent = new Intent(CreateGameActivity.this, GamesActivity.class);
                                intent.putExtra("LEAGUE_ID", leagueID);
                                startActivity(intent);
                            }
                            @Override
                            public void onError(int statusCode, String message) {
                                Toast.makeText(CreateGameActivity.this, "Create Game: "+message, Toast.LENGTH_SHORT).show();
                            }
                        });
                    }
                }
            }
        });
    }
}




