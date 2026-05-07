package com.bigleagues.game.ui;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import com.bigleagues.base.BaseAuthenticatedActivity;

import com.bigleagues.R;
import com.bigleagues.game.api.GameService;
import com.bigleagues.game.model.Game;

import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class CreateGameActivity extends BaseAuthenticatedActivity {

    EditText team1IDText, team2IDText, locationText, dateText, timeText;
    Button submitBtn, cancelBtn;

    private GameService api;
    private long validatedTeam1Id = -1;
    private long validatedTeam2Id = -1;
    private String validatedLocation = "";
    private String validatedDate = "";
    private String validatedTime = "";

    /** Holds the scheduled local date and time chosen by the user (default: now). */
    private final Calendar gameDateTime = Calendar.getInstance();

    private final SimpleDateFormat apiDateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.US);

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
        refreshDateTimeDisplay();
        setClickListeners();
    }

    private void refreshDateTimeDisplay() {
        DateFormat dateDisplay = android.text.format.DateFormat.getMediumDateFormat(this);
        DateFormat timeDisplay = android.text.format.DateFormat.getTimeFormat(this);
        dateText.setText(dateDisplay.format(gameDateTime.getTime()));
        timeText.setText(timeDisplay.format(gameDateTime.getTime()));
    }

    private void showDatePicker() {
        int y = gameDateTime.get(Calendar.YEAR);
        int m = gameDateTime.get(Calendar.MONTH);
        int d = gameDateTime.get(Calendar.DAY_OF_MONTH);
        new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
            gameDateTime.set(Calendar.YEAR, year);
            gameDateTime.set(Calendar.MONTH, month);
            gameDateTime.set(Calendar.DAY_OF_MONTH, dayOfMonth);
            refreshDateTimeDisplay();
        }, y, m, d).show();
    }

    private void showTimePicker() {
        int h = gameDateTime.get(Calendar.HOUR_OF_DAY);
        int min = gameDateTime.get(Calendar.MINUTE);
        boolean use24h = android.text.format.DateFormat.is24HourFormat(this);
        new TimePickerDialog(this, (view, hourOfDay, minute) -> {
            gameDateTime.set(Calendar.HOUR_OF_DAY, hourOfDay);
            gameDateTime.set(Calendar.MINUTE, minute);
            gameDateTime.set(Calendar.SECOND, 0);
            gameDateTime.set(Calendar.MILLISECOND, 0);
            refreshDateTimeDisplay();
        }, h, min, use24h).show();
    }

    private boolean validateForm(){
        String team1 = team1IDText.getText().toString().trim();
        String team2 = team2IDText.getText().toString().trim();
        String location = locationText.getText().toString().trim();

        if (TextUtils.isEmpty(team1) || TextUtils.isEmpty(team2) || TextUtils.isEmpty(location)) {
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

        validatedLocation = location;
        validatedDate = apiDateFormat.format(gameDateTime.getTime());
        validatedTime = String.format(Locale.US, "%02d:%02d:%02d",
                gameDateTime.get(Calendar.HOUR_OF_DAY),
                gameDateTime.get(Calendar.MINUTE),
                gameDateTime.get(Calendar.SECOND));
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

        dateText.setOnClickListener(v -> showDatePicker());
        timeText.setOnClickListener(v -> showTimePicker());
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
