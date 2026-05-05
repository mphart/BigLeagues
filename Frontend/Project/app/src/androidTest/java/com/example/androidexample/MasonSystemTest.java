package com.example.androidexample;

import com.bigleagues.game.model.Game;
import com.bigleagues.game.model.GameStat;

import org.json.JSONException;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.Assert.assertEquals;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.filters.LargeTest;

/**
 * JVM unit tests for game package parsing/filter behavior (mirrors logic in {@link com.bigleagues.game.api.GameService},
 * {@link com.bigleagues.game.api.GameStatsService}, and {@link com.bigleagues.game.ui.GamesActivity}).
 * Espresso UI flows are in {@code GameUiSystemTest} ({@code src/androidTest}).
 */
@RunWith(AndroidJUnit4.class)
@LargeTest
public class MasonSystemTest {

    // @Test
    // public void gameService_getGame_parsesIsoDatetimeIntoLocalDateAndTimeFields() throws JSONException {
    //     JSONObject response = new JSONObject();
    //     response.put("id", 88L);
    //     response.put("leagueID", 2L);
    //     response.put("location", "State Gym");
    //     response.put("team1ID", 1L);
    //     response.put("team2ID", 2L);
    //     response.put("time", "2026-06-01T16:30:00.000Z");
    //     response.put("status", "SCHEDULED");

    //     String isodatetime = response.getString("time");
    //     String date = isodatetime.split("T")[0];
    //     String time = isodatetime.split("T")[1].substring(0, 5);

    //     assertEquals("2026-06-01", date);
    //     assertEquals("16:30", time);

    //     Game g = new Game(
    //             response.getLong("id"),
    //             response.getLong("leagueID"),
    //             response.getLong("team1ID"),
    //             response.getLong("team2ID"),
    //             response.getString("location"),
    //             date,
    //             time,
    //             response.getString("status"),
    //             0
    //     );
    //     assertEquals(88L, g.id);
    //     assertEquals("State Gym", g.location);
    //     assertEquals("SCHEDULED", g.status);
    // }

    // @Test
    // public void gameService_getGameArray_mapsJsonRowToGame() throws JSONException {
    //     JSONObject json = new JSONObject();
    //     json.put("id", 100L);
    //     json.put("leagueID", 5L);
    //     json.put("team1ID", 7L);
    //     json.put("team2ID", 9L);
    //     json.put("location", "Arena");
    //     json.put("status", "IN_PROGRESS");

    //     Game g = new Game(
    //             json.getLong("id"),
    //             json.getLong("leagueID"),
    //             json.getLong("team1ID"),
    //             json.getLong("team2ID"),
    //             json.getString("location"),
    //             "",
    //             "",
    //             json.getString("status"),
    //             0
    //     );

    //     assertEquals(100L, g.id);
    //     assertEquals(5L, g.leagueID);
    //     assertEquals(7L, g.team1ID);
    //     assertEquals(9L, g.team2ID);
    //     assertEquals("Arena", g.location);
    //     assertEquals("IN_PROGRESS", g.status);
    // }

    // @Test
    // public void gameStatsService_getUserStats_mapsJsonRowToGameStat() throws JSONException {
    //     JSONObject json = new JSONObject();
    //     json.put("id", 400L);
    //     json.put("gameID", 50L);
    //     json.put("userID", 3L);
    //     json.put("statName", "POINTS");
    //     json.put("statValue", 21);

    //     GameStat stat = new GameStat(
    //             json.getLong("id"),
    //             json.getLong("gameID"),
    //             json.getLong("userID"),
    //             json.getString("statName"),
    //             json.getInt("statValue")
    //     );

    //     assertEquals(400L, stat.id);
    //     assertEquals(50L, stat.gameID);
    //     assertEquals(3L, stat.userID);
    //     assertEquals("POINTS", stat.statName);
    //     assertEquals(21, stat.statValue);
    // }

    // @Test
    // public void gamesActivity_filter_reducesListToMatchingStatus() {
    //     List<Game> gameList = new ArrayList<>();
    //     gameList.add(new Game(1L, 1L, 10L, 20L, "A", "", "", "SCHEDULED", 0));
    //     gameList.add(new Game(2L, 1L, 10L, 20L, "B", "", "", "COMPLETED", 0));
    //     gameList.add(new Game(3L, 1L, 10L, 20L, "C", "", "", "IN_PROGRESS", 0));

    //     String choice = "IN_PROGRESS";
    //     List<Game> filtered = gameList.stream()
    //             .filter(g -> g.status.equals(choice))
    //             .collect(Collectors.toList());

    //     assertEquals(1, filtered.size());
    //     assertEquals(3L, filtered.get(0).id);
    //     assertEquals("IN_PROGRESS", filtered.get(0).status);
    // }
}
