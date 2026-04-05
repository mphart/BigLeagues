package com.bigleagues.game.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.bigleagues.R;
import com.bigleagues.game.api.GameService;
import com.bigleagues.game.model.Game;
import com.bigleagues.game.model.GameStatus;

public class CreateGameActivity extends AppCompatActivity {

    EditText team1IDText, team2IDText, locationText, dateText, timeText;
    Button submitBtn, cancelBtn;

    private GameService api = new GameService(this);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_game);

        bindViews();

        setClickListeners();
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
                    Game g = new Game(
                            -1, // we don't know this yet
                            getIntent().getLongExtra("LEAGUE_ID", 0),
                            Integer.parseInt(team1IDText.getText().toString().trim()),
                            Integer.parseInt(team2IDText.getText().toString().trim()),
                            locationText.getText().toString().trim(),
                            dateText.getText().toString().trim(),
                            timeText.getText().toString().trim(),
                            "SCHEDULED",
                            0
                    );
                    long leagueID = getIntent().getLongExtra("LEAGUE_ID", 0);
                    api.createGame(leagueID, g, new GameService.Callback<Long>() {
                        @Override
                        public void onSuccess(Long data) {
                            Toast.makeText(CreateGameActivity.this, "Match Created", Toast.LENGTH_SHORT).show();

                            Intent intent = new Intent(CreateGameActivity.this, GamesActivity.class);
                            intent.putExtra("LEAGUE_ID", getIntent().getLongExtra("LEAGUE_ID", 0));
                            startActivity(intent);
                        }
                        @Override
                        public void onError(int statusCode, String message) {
                            Toast.makeText(CreateGameActivity.this, message, Toast.LENGTH_SHORT).show();
                        }
                    });
                }
            }
        });
    }
}



