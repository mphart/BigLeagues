package com.bigleagues.game.api;

import android.annotation.SuppressLint;
import android.content.Context;
import android.os.Build;
import android.util.Log;

import androidx.annotation.RequiresApi;

import com.android.volley.AuthFailureError;
import com.android.volley.Request;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.JsonArrayRequest;
import com.android.volley.toolbox.JsonObjectRequest;
import com.bigleagues.data.ApiEndpoints;
import com.bigleagues.data.SessionManager;
import com.bigleagues.data.StatusCode;
import com.bigleagues.data.VolleySingleton;
import com.bigleagues.game.model.Game;
import com.bigleagues.game.model.GameStream;

import org.json.JSONException;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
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
    private SessionManager session;

    public GameService(Context ctx){
        this.ctx = ctx.getApplicationContext();
        this.session = new SessionManager(this.ctx);
    }

    private Map<String, String> authHeaders() throws AuthFailureError {
        String token = session.getAccessToken();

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

    @SuppressLint("DefaultLocale")
    private String buildIsoUtc(String date, String time) {
        return date + "T" + time + "Z";
//        LocalDate parsedDate = null;
//        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
//            parsedDate = LocalDate.parse(date, DateTimeFormatter.ISO_LOCAL_DATE);
//            DateTimeFormatter timeParser = DateTimeFormatter.ofPattern("HH:mm");
//            LocalTime parsedTime = LocalTime.parse(time, timeParser);
//            return String.format(
//                    "%sT%02d:%02d:00.000Z",
//                    parsedDate,
//                    parsedTime.getHour(),
//                    parsedTime.getMinute()
//            );
//        } else {
//           return null;
//        }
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
                            String date = "";
                            String time = "";
                            String isodatetime = json.optString("time", "");
                            if (!isodatetime.isEmpty() && isodatetime.contains("T")) {
                                date = isodatetime.split("T")[0];
                                String[] timeParts = isodatetime.split("T");
                                if (timeParts.length > 1 && timeParts[1].length() >= 5) {
                                    time = timeParts[1].substring(0, 5);
                                }
                            }
                            Game g = new Game(
                                    json.getLong("id"),
                                    json.getLong("leagueID"),
                                    json.getLong("team1ID"),
                                    json.getLong("team2ID"),
                                    json.getString("location"),
                                    date,
                                    time,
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

    public void getGameStreams(long gameID, Callback<List<GameStream>> cb) {
        JsonArrayRequest jsonArrReq = new JsonArrayRequest(
                Request.Method.GET,
                ApiEndpoints.getGameStreamsUrl(gameID),
                null,
                response -> {
                    List<GameStream> streams = new ArrayList<>();
                    try {
                        for (int i = 0; i < response.length(); i++) {
                            if (response.isNull(i)) {
                                continue;
                            }
                            try {
                                JSONObject json = response.getJSONObject(i);
                                long id = json.optLong("id", -1);
                                String rawId = json.optString("id", "");
                                String sid = json.optString("streamId", "");
                                if (sid.isEmpty()) {
                                    sid = json.optString("stream_id", "");
                                }
                                if (sid.isEmpty()) {
                                    JSONObject streamObj = json.optJSONObject("stream");
                                    if (streamObj != null) {
                                        sid = streamObj.optString("id", "");
                                        if (sid.isEmpty()) {
                                            sid = streamObj.optString("streamId", "");
                                        }
                                        if (sid.isEmpty()) {
                                            sid = streamObj.optString("stream_id", "");
                                        }
                                        if (id < 0) {
                                            id = streamObj.optLong("id", -1);
                                        }
                                    }
                                }
                                if (sid.isEmpty() && !rawId.isEmpty()) {
                                    sid = rawId;
                                }
                                if (sid.isEmpty() && id >= 0) {
                                    sid = String.valueOf(id);
                                }
                                if (!sid.isEmpty()) {
                                    streams.add(new GameStream(id, sid));
                                }
                            } catch (JSONException notObject) {
                                try {
                                    long id = response.getLong(i);
                                    streams.add(new GameStream(id, String.valueOf(id)));
                                } catch (JSONException e) {
                                    streams.add(new GameStream(-1, response.getString(i)));
                                }
                            }
                        }
                    } catch (JSONException e) {
                        cb.onError(StatusCode.JSON_EXCEPTION.getCode(), "JSON[] error");
                        return;
                    }
                    Log.d("Volley Response", response.toString());
                    cb.onSuccess(streams);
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

    @RequiresApi(api = Build.VERSION_CODES.O)
    public void updateGame(long gameID, Game newGame, Callback<Game> cb){
        JSONObject body = new JSONObject();
        try{
            boolean isCloseOutUpdate = "COMPLETED".equalsIgnoreCase(newGame.status);
            if (newGame.status != null && !newGame.status.trim().isEmpty()) {
                body.put("status", newGame.status);
            }
            // Close-out updates should only send status/winner.
            if (!isCloseOutUpdate && newGame.location != null && !newGame.location.trim().isEmpty()) {
                body.put("location", newGame.location);
            }
            if (!isCloseOutUpdate
                    && newGame.date != null && !newGame.date.trim().isEmpty()
                    && newGame.time != null && !newGame.time.trim().isEmpty()) {
                body.put("time", buildIsoUtc(newGame.date, newGame.time));
            }
            if (newGame.result > 0) {
                body.put("winningTeamID", newGame.result);
            }
        } catch (DateTimeException e) {
            cb.onError(StatusCode.BAD_REQUEST.getCode(), "Invalid date/time. Use YYYY-MM-DD and HH:mm:ss.");
            return;
        } catch(JSONException e){
            cb.onError(StatusCode.JSON_EXCEPTION.getCode(), e.getMessage());
            return;
        }

        JsonObjectRequest req = new JsonObjectRequest(
                Request.Method.PUT,
                ApiEndpoints.UPDATE_GAME_URL.concat(""+gameID),
                body,
                response -> {
                    Log.d("Game Service", "updated game successfully");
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

    @RequiresApi(api = Build.VERSION_CODES.O)
    public void createGame(long leagueID, Game g, Callback<Long> cb){
        Log.d("Create Game Activity","Sending POST new game request");
        JSONObject body = new JSONObject();
        try {
            body.put("leagueID", leagueID);
            body.put("team1ID", g.team1ID);
            body.put("team2ID", g.team2ID);
            body.put("location", g.location);
            body.put("time", buildIsoUtc(g.date, g.time)); // expects YYYY-MM-DDTHH:SSZ
        } catch (DateTimeException e) {
            cb.onError(StatusCode.BAD_REQUEST.getCode(), "Invalid date/time. Use YYYY-MM-DD and HH:mm:ss.");
            Log.e("GameService", e.getMessage());
            return;
        } catch (JSONException e) {
            cb.onError(StatusCode.JSON_EXCEPTION.getCode(), e.getMessage());
            Log.e("GameService", e.getMessage());
            return;
        }

        JsonObjectRequest req = new JsonObjectRequest(
                Request.Method.POST,
                ApiEndpoints.POST_GAME_URL,
                body,
                response -> {
                    Log.d("Volley Response", response.toString());
                    cb.onSuccess(-1L);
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
