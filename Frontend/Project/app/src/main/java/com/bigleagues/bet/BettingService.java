package com.bigleagues.bet;

import android.content.Context;
import android.util.Log;

import com.android.volley.AuthFailureError;
import com.android.volley.Request;
import com.android.volley.toolbox.JsonArrayRequest;
import com.android.volley.toolbox.JsonObjectRequest;
import com.bigleagues.Service;
import com.bigleagues.bet.model.Bet;
import com.bigleagues.data.ApiEndpoints;
import com.bigleagues.data.StatusCode;
import com.bigleagues.data.VolleySingleton;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BettingService extends Service {

    public BettingService(Context ctx) {
        super(ctx);
    }

    /**
     * Reads wallet balance from typical backend shapes: {@code balance}, {@code walletBalance}, or {@code amount}.
     */
    private static Double parseWalletBalance(JSONObject response) {
        if (response == null) {
            return null;
        }
        double v = response.optDouble("balance", Double.NaN);
        if (!Double.isNaN(v)) {
            return v;
        }
        v = response.optDouble("walletBalance", Double.NaN);
        if (!Double.isNaN(v)) {
            return v;
        }
        v = response.optDouble("amount", Double.NaN);
        return Double.isNaN(v) ? null : v;
    }

    public void getUserBalance(Callback<Double> cb){
        JsonObjectRequest req = new JsonObjectRequest(
                Request.Method.GET,
                ApiEndpoints.GET_BALANCE_URL,
                null,
                response -> {
                    Log.d("Volley Response", response.toString());
                    Double balance = parseWalletBalance(response);
                    if (balance == null) {
                        cb.onError(StatusCode.JSON_EXCEPTION.getCode(), "Missing balance in wallet response");
                        return;
                    }
                    cb.onSuccess(balance);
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

    /** POST body uses {@code amount}; response balance parsed via {@link #parseWalletBalance}. */
    public void increaseUserBalance(double amount, Callback<Double> cb){
        JSONObject body = new JSONObject();
        try{
            body.put("amount", amount);
        } catch(JSONException e){
            cb.onError(StatusCode.JSON_EXCEPTION.getCode(), "JSON Error in BettingService.increaseUserBalance() - body");
            return;
        }
        JsonObjectRequest req = new JsonObjectRequest(
                Request.Method.POST,
                ApiEndpoints.POST_WALLET_URL,
                body,
                response -> {
                    Log.d("Volley Response", response.toString());
                    Double balance = parseWalletBalance(response);
                    if (balance == null) {
                        cb.onError(StatusCode.JSON_EXCEPTION.getCode(), "Missing balance in top-up response");
                        return;
                    }
                    cb.onSuccess(balance);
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

    public void createBet(Bet bet, Callback<Bet> cb){
        // create json body
        JSONObject body = new JSONObject();
        try {
            body.put("gameId", bet.getGameId());
            body.put("betType", bet.getStatName());
            body.put("amount", bet.getAmount());
            if(bet.getTeamId() > 0) body.put("targetTeamId", bet.getTeamId());
            if(bet.getPlayerId() > 0) body.put("targetPlayerId", bet.getPlayerId());
        } catch(JSONException e){
            cb.onError(StatusCode.JSON_EXCEPTION.getCode(), "JSON Error in BettingService.createBet() - body");
            return;
        }

        // create the request
        JsonObjectRequest req = new JsonObjectRequest(
                Request.Method.POST,
                ApiEndpoints.POST_BET_URL,
                body,
                response -> {
                    // Log the response for debugging purposes
                    Log.d("Volley Response", response.toString());
                    try{
                        Bet b = new Bet(
                                response.getLong("betId"),
                                response.getString("betType"),
                                -1,
                                response.getInt("amount"),
                                response.getString("status"),
                                response.getLong("gameId"),
                                response.getString("targetTeamId") == null ? -1 : response.getLong("targetTeamId"),
                                response.getString("targetPlayerId") == null ? -1 : response.getLong("targetPlayerId")
                        );
                        cb.onSuccess(b);
                    } catch(JSONException e){
                        cb.onError(StatusCode.JSON_EXCEPTION.getCode(), "JSON Error in BettingService.createBet() - response");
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

    public void getUserBets(Callback<List<Bet>> cb){
        JsonArrayRequest jsonArrReq = new JsonArrayRequest(
                Request.Method.GET, // HTTP method (GET request)
                ApiEndpoints.GET_BETS_URL, // API URL
                null, // Request body
                response -> {
                    List<Bet> bets = new ArrayList<>();
                    for(int i = 0; i < response.length(); i++){
                        JSONObject json;
                        try {
                            json = response.getJSONObject(i);
                            Bet b = new Bet(
                                    json.getLong("betId"),
                                    json.getString("statname"),
                                    json.getLong("statId"),
                                    json.getInt("amount"),
                                    json.getString("status"),
                                    json.getLong("gameId"),
                                    json.getLong("teamId"),
                                    json.getLong("playerId")

                            );
                            bets.add(b);
                        } catch (JSONException e) {
                            cb.onError(StatusCode.JSON_EXCEPTION.getCode(), "JSON[] error");
                        }
                    }
                    // Log the response for debugging purposes
                    Log.d("Volley Response", response.toString());
                    cb.onSuccess(bets);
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

}
