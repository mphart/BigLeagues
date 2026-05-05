package com.bigleagues.game.ui;

import com.bigleagues.base.BaseAuthenticatedActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.bigleagues.R;
import com.bigleagues.data.PermissionBits;
import com.bigleagues.data.SessionManager;
import com.bigleagues.game.adapter.GameAdapter;
import com.bigleagues.game.api.GameService;
import com.bigleagues.game.model.Game;
import com.bigleagues.navigation.BottomNavHelper;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class GamesActivity extends BaseAuthenticatedActivity {
    // UI components
    private Button btnCreateGame, btnGamesActivityFilter;
    private TextView gameListHeader;
    private Spinner spnGamesActivityFilter;
    private RecyclerView recyclerView;
    private GameAdapter adapter;
    private SessionManager sessionManager;

    private List<Game> gameList = new ArrayList<>();
    private List<Game> filteredGameList = new ArrayList<>();
    private long leagueID = -1;

    private GameService api;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_games);

        sessionManager = new SessionManager(this);
        // Initializing UI components
        bindViews();
        BottomNavHelper.setup(this, BottomNavHelper.TAB_NONE);
        api = new GameService(this);

        recyclerView.setLayoutManager(new LinearLayoutManager(GamesActivity.this));
        adapter = new GameAdapter(GamesActivity.this, filteredGameList);
        recyclerView.setAdapter(adapter);

        setOnClickListeners();

        leagueID = getIntent().getLongExtra("LEAGUE_ID", -1);
        if (leagueID <= 0) {
            Toast.makeText(this, "Missing league context for games", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        api.getGameArray(leagueID, new GameService.Callback<List<Game>>(){
            @Override
            public void onSuccess(List<Game> data) {
                gameListHeader.setText("Showing "+data.size()+" games");

                gameList = data;
                filteredGameList = new ArrayList<>(gameList);
                adapter = new GameAdapter(GamesActivity.this, filteredGameList);
                recyclerView.setAdapter(adapter);

                if(data.size() <= 0){
                    gameListHeader.setText("Showing 0 games (No games found)");
                }
            }
            @Override
            public void onError(int statusCode, String message) {
                String friendly = statusCode == 400
                        ? "This league has no valid game feed yet."
                        : "Failed to load games: " + message;
                Toast.makeText(GamesActivity.this, friendly, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void bindViews(){
        btnCreateGame = findViewById(R.id.btnCreateGame);
        btnGamesActivityFilter = findViewById(R.id.btnGamesActivityFilter);
        gameListHeader = findViewById(R.id.game_list_header);
        recyclerView = findViewById(R.id.recyclerViewGames);

        spnGamesActivityFilter = findViewById(R.id.spnGamesActivityFilter);
        String[] states = {"All", "COMPLETED", "IN_PROGRESS", "SCHEDULED"};
        ArrayAdapter<String> stateAdapter =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_spinner_item,
                        states
                );
        stateAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spnGamesActivityFilter.setAdapter(stateAdapter);
        btnCreateGame.setVisibility(sessionManager.hasPermission(PermissionBits.Role.CREATE_GAME) ? View.VISIBLE : View.GONE);
    }

    private void setOnClickListeners(){
        btnCreateGame.setOnClickListener(new View.OnClickListener(){
            @Override
            public void onClick(View view) {
                Intent intent = new Intent(GamesActivity.this, CreateGameActivity.class);
                intent.putExtra("LEAGUE_ID", leagueID);
                startActivity(intent);
            }
        });
        btnGamesActivityFilter.setOnClickListener(v -> {

            filteredGameList = new ArrayList<>(gameList);
            String choice = spnGamesActivityFilter.getSelectedItem().toString();
            if(!choice.equals("All")){
                filteredGameList = gameList.stream()
                        .filter(g -> g.status.equals(choice)).collect(Collectors.toList());
            }

            GameAdapter adapter = new GameAdapter(GamesActivity.this, filteredGameList);
            recyclerView.setAdapter(adapter);
        });
    }
}

