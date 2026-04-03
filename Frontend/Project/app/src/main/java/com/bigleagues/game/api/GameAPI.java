package com.bigleagues.game.api;

import static android.content.Context.MODE_PRIVATE;

import android.content.Context;
import android.content.SharedPreferences;

import com.android.volley.AuthFailureError;
import com.android.volley.VolleyError;
import com.bigleagues.game.model.Game;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public class GameAPI {


    public interface Callback<T> {
        void onSuccess(T data);
        void onError(int statusCode, String message);
    }

    private Context ctx;
//    private SessionManager session;

    public GameAPI(Context ctx){
        this.ctx = ctx;
    }

    private Map<String, String> authHeaders() throws AuthFailureError {
//        String token = session.getToken();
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

    public Game getGameArray(long leagueID){

    }

    public Game getGame(long gameID, Callback<Game> cb){

    }

    public void updateGame(long gameID, Game newGame, Callback<Game> cb){

    }

    public void createGame(Game g, Callback<Long> cb){

    }

    public void deleteGame(long gameID, Callback<Game> cb){

    }

}
