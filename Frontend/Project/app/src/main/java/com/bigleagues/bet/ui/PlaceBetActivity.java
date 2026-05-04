package com.bigleagues.bet.ui;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.ImageButton;

import androidx.appcompat.app.AppCompatActivity;

import com.bigleagues.R;
import com.bigleagues.Service;
import com.bigleagues.bet.BettingService;
import com.bigleagues.bet.model.Bet;
import com.bigleagues.game.ui.GameInfoActivity;

public class PlaceBetActivity extends AppCompatActivity {

    ImageButton backButton;
    Button placeBetButton;

    BettingService betService;

    @Override
    protected void onCreate(Bundle savedInstanceState){
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_bet_place);

        betService = new BettingService(this);

        bindViews();
        setOnClickListeners();

    }

    private void bindViews() {
        backButton = findViewById(R.id.placebetBtnBack);
        placeBetButton = findViewById(R.id.btnPlaceBet);
    }

    private void setOnClickListeners() {
        backButton.setOnClickListener(v -> {
            startActivity(new Intent(PlaceBetActivity.this, GameInfoActivity.class));
        });
        placeBetButton.setOnClickListener(v -> {
            Bet b = new Bet(
                    0, "", 1, 2, "", 3, 4, 5
            );
            //long betId, String statname, long statId, int amount, String completed, long gameId, long teamId, long playerId
            betService.createBet(b, new Service.Callback<Bet>() {
                @Override
                public void onSuccess(Bet data) {}
                @Override
                public void onError(int statusCode, String message) {
                    Log.d("Betting Feature", "unable to place bet: " + message);
                }
            });
            startActivity(new Intent(PlaceBetActivity.this, ViewBetActivity.class));
        });
    }


}
