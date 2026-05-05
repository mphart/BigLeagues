package com.bigleagues.bet.ui;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bigleagues.R;
import com.bigleagues.Service;
import com.bigleagues.bet.BetAdapter;
import com.bigleagues.bet.BettingService;
import com.bigleagues.bet.model.Bet;
import com.bigleagues.data.PermissionBits;
import com.bigleagues.data.SessionManager;

import java.util.ArrayList;
import java.util.List;

public class ViewBetActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private TextView emptyView;
    private Button backButton;

    private BettingService bettingService;
    private final List<Bet> userBets = new ArrayList<>();
    private BetAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_view_bets);

        SessionManager sessionManager = new SessionManager(this);
        if (!sessionManager.hasPermission(PermissionBits.Role.BET)) {
            Toast.makeText(this, "Betting is not available for this account", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        bettingService = new BettingService(this);

        bindViews();
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new BetAdapter(userBets);
        recyclerView.setAdapter(adapter);

        backButton.setOnClickListener(v -> finish());

        loadBets();
    }

    private void bindViews() {
        recyclerView = findViewById(R.id.rvBets);
        emptyView = findViewById(R.id.tvEmptyState);
        backButton = findViewById(R.id.viewbetsBtnBack);
    }

    private void updateEmptyState() {
        boolean empty = userBets.isEmpty();
        emptyView.setVisibility(empty ? View.VISIBLE : View.GONE);
        recyclerView.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    private void loadBets() {
        bettingService.getUserBets(new Service.Callback<List<Bet>>() {
            @Override
            public void onSuccess(List<Bet> data) {
                userBets.clear();
                if (data != null) {
                    userBets.addAll(data);
                }
                adapter.notifyDataSetChanged();
                updateEmptyState();
            }

            @Override
            public void onError(int statusCode, String message) {
                Log.d("Betting", "getUserBets error: " + message);
                Toast.makeText(ViewBetActivity.this,
                        message != null && !message.isEmpty() ? message : "Could not load bets",
                        Toast.LENGTH_LONG).show();
                userBets.clear();
                adapter.notifyDataSetChanged();
                updateEmptyState();
            }
        });
    }
}
