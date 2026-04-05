package com.bigleagues.game.api;

import static android.content.Context.MODE_PRIVATE;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.util.Log;
import android.view.View;

import com.android.volley.AuthFailureError;
import com.android.volley.Request;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.JsonArrayRequest;
import com.android.volley.toolbox.JsonObjectRequest;
import com.bigleagues.data.ApiEndpoints;
import com.bigleagues.data.StatusCode;
import com.bigleagues.data.VolleySingleton;
import com.bigleagues.game.model.Game;
import com.bigleagues.game.ui.GameInfoActivity;
import com.bigleagues.game.ui.GamesActivity;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GameService {

    public interface Callback<T> {
        void onSuccess(T data);
        void onError(int statusCode, String message);
    }

    private Context ctx;
//    private SessionManager session; TODO

    public GameService(Context ctx){
        this.ctx = ctx;
    }

    private Map<String, String> authHeaders() throws AuthFailureError {
//        String token = session.getToken(); not yet implemented TODO
        SharedPreferences prefs = ctx.getSharedPreferences("app", MODE_PRIVATE);
        String token = prefs.getString("token", "abcd");

        if (token == null || token.isEmpty()) {
            throw new AuthFailureError("Missing token, please sign in");
        }

        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer " + token);
        headers.put("Content-Type", "application/json");

        return headers;
    }

    private String parseError(VolleyError error) {

        if (error.networkResponse != null && error.networkResponse.data != null) {
            return new String(error.networkResponse.data, StandardCharsets.UTF_8);
        }

        if (error.getMessage() != null) {
            return error.getMessage();
        }

        return "Unknown error";
    }

    public void getGameArray(long leagueID, Callback<List<Game>> cb){
        JsonArrayRequest jsonArrReq = new JsonArrayRequest(
                Request.Method.GET, // HTTP method (GET request)
                ApiEndpoints.GET_GAMES_ARRAY.concat(""+leagueID), // API URL
                null, // Request body
                response -> {
                    List<Game> games = new ArrayList<>();
                    for(int i = 0; i < response.length(); i++){
                        JSONObject json;
                        try {
                            json = response.getJSONObject(i);
                            Game g = new Game(
                                    json.getLong("id"),
                                    json.getLong("leagueID"),
                                    json.getLong("team1ID"),
                                    json.getLong("team2ID"),
                                    json.getString("location"),
                                    "",
                                    "",
                                    json.getString("status"),
                                    0
                            );
                            games.add(g);
                        } catch (JSONException e) {
                            cb.onError(StatusCode.JSON_EXCEPTION.getCode(), "JSON[] error");
                        }
                    }
                    // Log the response for debugging purposes
                    Log.d("Volley Response", response.toString());
                    cb.onSuccess(games);
                },
                error -> {
                    Log.e("Volley Error", error.toString());
                    cb.onError(
                            error.networkResponse == null ? StatusCode.UNKNOWN.getCode() : error.networkResponse.statusCode,
                            parseError(error)
                    );
                }) {
            @Override
            public Map<String, String> getHeaders() throws AuthFailureError {
                return authHeaders();
            }
        };

        // Adding request to the Volley request queue
        VolleySingleton.getInstance(ctx).addToRequestQueue(jsonArrReq);
    }

    public void getGame(long gameID, Callback<Game> cb){
        JsonObjectRequest req = new JsonObjectRequest(
                Request.Method.GET,
                ApiEndpoints.GET_GAME_URL.concat(""+gameID),
                null,
                response -> {
                    // Log the response for debugging purposes
                    Log.d("Volley Response", response.toString());
                    try{
                        long id = response.getLong("id");
                        long leagueID = response.getLong("leagueID");
                        String location = response.getString("location");
                        long team1ID = response.getLong("team1ID");
                        long team2ID = response.getLong("team2ID");
                        String isodatetime = response.getString("time");
                        String date = isodatetime.split("T")[0];
                        String time = isodatetime.split("T")[1].substring(0,5);
                        String status = response.getString("status");
                        Game g = new Game(id, leagueID, team1ID, team2ID, location, date, time, status, 0);
                        cb.onSuccess(g);
                    } catch(JSONException e){
                        cb.onError(StatusCode.JSON_EXCEPTION.getCode(), "JSON Exception");
                    }
                },
                error -> {
                    Log.e("Volley Error", error.toString());
                    cb.onError(
                            error.networkResponse == null ? StatusCode.UNKNOWN.getCode() : error.networkResponse.statusCode,
                            parseError(error)
                    );
                }
        ){
            @Override
            public Map<String, String> getHeaders() throws AuthFailureError {
                return authHeaders();
            }
        };

        // Adding request to the Volley request queue
        VolleySingleton.getInstance(ctx).addToRequestQueue(req);
    }

    public void updateGame(long gameID, Game newGame, Callback<Game> cb){
        JSONObject body = new JSONObject();
        try{
            body.put("status", newGame.status);
            body.put("location", newGame.location);
            body.put("time", newGame.date+"T"+newGame.time+":00Z");
        } catch(JSONException e){
            cb.onError(StatusCode.JSON_EXCEPTION.getCode(), e.getMessage());
        }

        JsonObjectRequest req = new JsonObjectRequest(
                Request.Method.PUT,
                ApiEndpoints.UPDATE_GAME_URL.concat(""+gameID),
                body,
                response -> {
                    Log.d("Volley Response", response.toString());
                    cb.onSuccess(newGame);
                },
                error -> {
                    Log.e("Volley Error", error.toString());
                    cb.onError(
                            error.networkResponse == null ? StatusCode.UNKNOWN.getCode() : error.networkResponse.statusCode,
                            parseError(error)
                    );
                }) {
            @Override
            public Map<String, String> getHeaders() throws AuthFailureError {
                return authHeaders();
            }
        };

        // Adding request to the Volley request queue
        VolleySingleton.getInstance(ctx).addToRequestQueue(req);
    }

    public void createGame(long leagueID, Game g, Callback<Long> cb){
        Log.d("Create Game Activity","Sending POST new game request");
        JSONObject body = new JSONObject();
        try {
            body.put("leagueID", leagueID);
            body.put("team1ID", g.team1ID);
            body.put("team2ID", g.team2ID);
            body.put("location", g.location);
            body.put("time", g.date+"T"+g.time+":00.000Z");
        } catch (JSONException e) {
            cb.onError(StatusCode.JSON_EXCEPTION.getCode(), e.getMessage());
        }

        JsonObjectRequest req = new JsonObjectRequest(
                Request.Method.POST,
                ApiEndpoints.GAMES_POST_URL,
                body,
                response -> {
                    try {
                        Log.d("Volley Response", response.toString());
                        cb.onSuccess(response.getLong("leagueID"));
                    } catch(JSONException e){
                        cb.onError(
                                StatusCode.JSON_EXCEPTION.getCode(),
                                "JSON error"
                        );
                        Log.e("Volley Error", e.getMessage());
                    }
                },
                error -> {
                    Log.e("Volley Error", error.toString());
                    cb.onError(
                            error.networkResponse == null ? StatusCode.UNKNOWN.getCode() : error.networkResponse.statusCode,
                            parseError(error)
                    );
                })
        {
            @Override
            public Map<String, String> getHeaders() throws AuthFailureError {
                return authHeaders();
            }
        };

        // Adding request to the Volley request queue
        VolleySingleton.getInstance(ctx).addToRequestQueue(req);
    }

    public void deleteGame(long gameID, Callback<Game> cb){
        JsonObjectRequest req = new JsonObjectRequest(
                Request.Method.DELETE,
                ApiEndpoints.DELETE_GAME_URL.concat(""+gameID),
                null,
                response -> {
                        // Log the response for debugging purposes
                        Log.d("Volley Response", response.toString());
                        cb.onSuccess(null);
                },
                error -> {
                        // Log the error details
                        Log.e("Volley Error", error.toString());
                        cb.onError(
                                error.networkResponse == null ? StatusCode.UNKNOWN.getCode() : error.networkResponse.statusCode,
                                parseError(error)
                        );
                }) {
            @Override
            public Map<String, String> getHeaders() throws AuthFailureError {
                return authHeaders();
            }
        };

        // Adding request to the Volley request queue
        VolleySingleton.getInstance(ctx).addToRequestQueue(req);
    }
}
