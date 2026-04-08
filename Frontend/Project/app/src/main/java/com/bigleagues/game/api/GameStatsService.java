package com.bigleagues.game.api;

import static android.content.Context.MODE_PRIVATE;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import com.android.volley.AuthFailureError;
import com.android.volley.Request;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.JsonArrayRequest;
import com.android.volley.toolbox.JsonObjectRequest;
import com.bigleagues.data.ApiEndpoints;
import com.bigleagues.data.StatusCode;
import com.bigleagues.data.VolleySingleton;
import com.bigleagues.game.model.Game;
import com.bigleagues.game.model.GameStat;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GameStatsService {

    public interface Callback<T> {
        void onSuccess(T data);
        void onError(int statusCode, String message);
    }

    private Context ctx;
//    private SessionManager session; TODO

    public GameStatsService(Context ctx){
        this.ctx = ctx;
    }

    private Map<String, String> authHeaders() throws AuthFailureError {
//        String token = session.getToken(); not yet implemented TODO
        SharedPreferences prefs = ctx.getSharedPreferences("app", MODE_PRIVATE);
        String token = prefs.getString("token", null);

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

    public void getUserStats(long userID, GameStatsService.Callback<List<GameStat>> cb){
        JsonArrayRequest jsonArrReq = new JsonArrayRequest(
                Request.Method.GET, // HTTP method (GET request)
                ApiEndpoints.GET_USER_STATS_URL + userID,
                null, // Request body
                response -> {
                    List<GameStat> stats = new ArrayList<>();
                    for(int i = 0; i < response.length(); i++){
                        JSONObject json;
                        try {
                            json = response.getJSONObject(i);
                            GameStat stat = new GameStat(
                                    json.getLong("id"),
                                    json.getLong("gameID"),
                                    json.getLong("userID"),
                                    json.getString("statName"),
                                    json.getInt("statValue")
                            );
                            stats.add(stat);
                        } catch (JSONException e) {
                            cb.onError(StatusCode.JSON_EXCEPTION.getCode(), "JSON[] error");
                        }
                    }
                    // Log the response for debugging purposes
                    Log.d("Volley Response", response.toString());
                    cb.onSuccess(stats);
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

    public void getGameStats(long gameID, GameStatsService.Callback<List<GameStat>> cb){
        JsonArrayRequest jsonArrReq = new JsonArrayRequest(
                Request.Method.GET, // HTTP method (GET request)
                ApiEndpoints.GET_GAME_STATS_URL + gameID,
                null, // Request body
                response -> {
                    List<GameStat> stats = new ArrayList<>();
                    for(int i = 0; i < response.length(); i++){
                        JSONObject json;
                        try {
                            json = response.getJSONObject(i);
                            long userID = -1;
                            if(json.getString("userID").equals(null)){
                                userID = json.getLong("userID");
                            }
                            GameStat stat = new GameStat(
                                    json.getLong("statID"),
                                    json.getLong("gameID"),
                                    userID,
                                    json.getString("statName"),
                                    json.getInt("statValue")
                            );
                            stats.add(stat);
                        } catch (JSONException e) {
                            Log.e("StatsService", e.getMessage());
                            cb.onError(StatusCode.JSON_EXCEPTION.getCode(), "JSON[] error");
                        }
                    }
                    // Log the response for debugging purposes
                    Log.d("Volley Response", response.toString());
                    cb.onSuccess(stats);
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

    public void updateStat(long gameID, List<GameStat> stats, GameStatsService.Callback<Game> cb){
        JSONArray body = new JSONArray();
        try{
            for(int i = 0; i < stats.size(); i++){
                JSONObject jsonObj = new JSONObject();
                GameStat stat = stats.get(i);
                jsonObj.put("gameID", gameID);
                jsonObj.put("statName", stat.statName);
                jsonObj.put("statValue", stat.statValue);
                if(stat.userID >= 0){
                    jsonObj.put("userID", stat.userID);
                }
                body.put(jsonObj);
            }
        } catch(JSONException e){
            cb.onError(StatusCode.JSON_EXCEPTION.getCode(), e.getMessage());
            return;
        }

        JsonArrayRequest req = new JsonArrayRequest(
                Request.Method.PUT,
                ApiEndpoints.UPDATE_STATS_URL + gameID,
                body,
                response -> {
                    Log.d("Volley Response", response.toString());
                    cb.onSuccess(null);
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

    public void createStat(List<GameStat> stats, GameStatsService.Callback<Long> cb){
        JSONArray body = new JSONArray();
        try{
            for(int i = 0; i < stats.size(); i++){
                JSONObject jsonObj = new JSONObject();
                GameStat stat = stats.get(i);
                jsonObj.put("gameID", stat.gameID);
                jsonObj.put("statName", stat.statName);
                jsonObj.put("statValue", stat.statValue);
                if(stat.userID >= 0){
                    jsonObj.put("userID", stat.userID);
                }
                body.put(jsonObj);
            }
        } catch(JSONException e){
            cb.onError(StatusCode.JSON_EXCEPTION.getCode(), e.getMessage());
            return;
        }

        JsonArrayRequest req = new JsonArrayRequest(
                Request.Method.POST,
                ApiEndpoints.POST_STATS_URL,
                body,
                response -> {
                    try {
                        Log.d("Volley Response", response.toString());
                        JSONObject obj = response.getJSONObject(0);
                        cb.onSuccess(obj.getLong("id"));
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

    public void deleteStat(long statID, GameStatsService.Callback<Long> cb){
        JsonObjectRequest req = new JsonObjectRequest(
                Request.Method.DELETE,
                ApiEndpoints.DELETE_STATS_URL + statID,
                null,
                response -> {
                    // Log the response for debugging purposes
                    Log.d("Volley Response", response.toString());
                    cb.onSuccess(statID);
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
