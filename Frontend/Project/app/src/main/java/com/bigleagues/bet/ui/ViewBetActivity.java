package com.bigleagues.bet.ui;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bigleagues.R;
import com.bigleagues.Service;
import com.bigleagues.bet.BetAdapter;
import com.bigleagues.bet.BettingService;
import com.bigleagues.bet.model.Bet;
import com.bigleagues.game.adapter.GameAdapter;
import com.bigleagues.game.ui.GamesActivity;
import com.bigleagues.profile.EditUserActivity;

import java.util.ArrayList;
import java.util.List;

public class ViewBetActivity extends AppCompatActivity {

    RecyclerView recyclerView;
    Button backButton;

    BettingService bettingService;

    @Override
    protected void onCreate(Bundle savedInstanceState){
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_view_bets);

        bindViews();
        setOnClickListeners();

        final List<Bet>[] userBets = new List[]{new ArrayList<>()};
        bettingService.getUserBets(new Service.Callback<List<Bet>>() {
            @Override
            public void onSuccess(List<Bet> data) {
                userBets[0] = data;
            }
            @Override
            public void onError(int statusCode, String message) {
                Log.d("Betting Feature", "error getting user's bets: " + message);
            }
        });

        recyclerView.setLayoutManager(new LinearLayoutManager(ViewBetActivity.this));
        BetAdapter adapter = new BetAdapter(this, userBets[0]);
        recyclerView.setAdapter(adapter);
    }

    private void bindViews() {
        recyclerView = findViewById(R.id.rvBets);
        backButton = findViewById(R.id.viewbetsBtnBack);
    }

    private void setOnClickListeners() {
        backButton.setOnClickListener(v -> {
            startActivity(new Intent(ViewBetActivity.this, EditUserActivity.class));
        });
    }

}
