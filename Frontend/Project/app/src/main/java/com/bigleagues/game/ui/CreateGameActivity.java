package com.bigleagues.game.ui;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import com.bigleagues.base.BaseAuthenticatedActivity;

import com.bigleagues.R;
import com.bigleagues.game.api.GameService;
import com.bigleagues.game.model.Game;
import com.bigleagues.team.TeamService;
import com.bigleagues.team.model.Team;

import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class CreateGameActivity extends BaseAuthenticatedActivity {

    Spinner team1Spinner, team2Spinner;
    EditText locationText, dateText, timeText;
    Button submitBtn, cancelBtn;

    private GameService api;
    private TeamService teamService;
    private long validatedTeam1Id = -1;
    private long validatedTeam2Id = -1;
    private String validatedLocation = "";
    private String validatedDate = "";
    private String validatedTime = "";

    /** Holds the scheduled local date and time chosen by the user (default: now). */
    private final Calendar gameDateTime = Calendar.getInstance();
    private final List<TeamOption> teamOptions = new ArrayList<>();

    private final SimpleDateFormat apiDateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.US);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_game);
        api = new GameService(this);
        teamService = new TeamService(this);

        long leagueID = getIntent().getLongExtra("LEAGUE_ID", -1);
        if (leagueID <= 0) {
            Toast.makeText(this, "Missing league context for game creation", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        bindViews();
        refreshDateTimeDisplay();
        loadLeagueTeams(leagueID);
        setClickListeners();
    }

    private void loadLeagueTeams(long leagueID) {
        teamOptions.clear();
        teamOptions.add(new TeamOption(-1, "Select Team"));
        updateTeamSpinners();

        teamService.getLeagueTeams(leagueID, new TeamService.Callback<List<Team>>() {
            @Override
            public void onSuccess(List<Team> teams) {
                teamOptions.clear();
                teamOptions.add(new TeamOption(-1, "Select Team"));
                if (teams != null) {
                    for (Team team : teams) {
                        if (team == null || team.id == null || team.id <= 0) {
                            continue;
                        }
                        String label = (team.name != null && !team.name.trim().isEmpty())
                                ? team.name.trim()
                                : "Team " + team.id;
                        teamOptions.add(new TeamOption(team.id, label));
                    }
                }
                updateTeamSpinners();
                if (teamOptions.size() <= 2) {
                    Toast.makeText(CreateGameActivity.this, "At least two teams are required", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onError(int statusCode, String message) {
                Toast.makeText(CreateGameActivity.this, "Unable to load teams: " + message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void updateTeamSpinners() {
        ArrayAdapter<TeamOption> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                teamOptions
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        team1Spinner.setAdapter(adapter);
        team2Spinner.setAdapter(adapter);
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
        String location = locationText.getText().toString().trim();

        if (TextUtils.isEmpty(location)) {
            Toast.makeText(this, "All fields are required", Toast.LENGTH_SHORT).show();
            return false;
        }

        TeamOption selectedTeam1 = (TeamOption) team1Spinner.getSelectedItem();
        TeamOption selectedTeam2 = (TeamOption) team2Spinner.getSelectedItem();

        if (selectedTeam1 == null || selectedTeam2 == null
                || selectedTeam1.teamId <= 0 || selectedTeam2.teamId <= 0) {
            Toast.makeText(this, "Select both teams", Toast.LENGTH_SHORT).show();
            return false;
        }

        validatedTeam1Id = selectedTeam1.teamId;
        validatedTeam2Id = selectedTeam2.teamId;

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
        team1Spinner = findViewById(R.id.team1_spinner);
        team2Spinner = findViewById(R.id.team2_spinner);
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

    private static class TeamOption {
        final long teamId;
        final String label;

        TeamOption(long teamId, String label) {
            this.teamId = teamId;
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }
}
