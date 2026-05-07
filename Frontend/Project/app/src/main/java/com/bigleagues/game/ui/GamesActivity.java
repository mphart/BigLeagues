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
import com.bigleagues.team.TeamService;
import com.bigleagues.team.model.Team;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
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
    private TeamService teamService;
    private final Map<Long, String> teamNamesById = new HashMap<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_games);

        sessionManager = new SessionManager(this);
        // Initializing UI components
        bindViews();
        BottomNavHelper.setup(this, BottomNavHelper.TAB_NONE);
        api = new GameService(this);
        teamService = new TeamService(this);

        recyclerView.setLayoutManager(new LinearLayoutManager(GamesActivity.this));
        adapter = new GameAdapter(GamesActivity.this, filteredGameList, teamNamesById);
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
                fetchTeamNamesForGames(gameList);
                refreshAdapter();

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

            fetchTeamNamesForGames(filteredGameList);
            refreshAdapter();
        });
    }

    private void refreshAdapter() {
        adapter = new GameAdapter(GamesActivity.this, filteredGameList, teamNamesById);
        recyclerView.setAdapter(adapter);
    }

    private void fetchTeamNamesForGames(List<Game> games) {
        if (games == null || games.isEmpty()) {
            return;
        }

        Set<Long> missingTeamIds = new HashSet<>();
        for (Game game : games) {
            if (game == null) {
                continue;
            }
            if (game.team1ID > 0 && !teamNamesById.containsKey(game.team1ID)) {
                missingTeamIds.add(game.team1ID);
            }
            if (game.team2ID > 0 && !teamNamesById.containsKey(game.team2ID)) {
                missingTeamIds.add(game.team2ID);
            }
        }

        for (Long teamId : missingTeamIds) {
            teamService.getTeam(teamId, new TeamService.Callback<Team>() {
                @Override
                public void onSuccess(Team team) {
                    if (team == null || team.id == null) {
                        return;
                    }
                    String fallback = "Team #" + team.id;
                    String displayName = (team.name != null && !team.name.trim().isEmpty())
                            ? team.name.trim()
                            : fallback;
                    teamNamesById.put(team.id, displayName);
                    if (adapter != null) {
                        adapter.notifyDataSetChanged();
                    }
                }

                @Override
                public void onError(int statusCode, String message) {
                    // Keep fallback label in adapter when lookup fails.
                }
            });
        }
    }
}

