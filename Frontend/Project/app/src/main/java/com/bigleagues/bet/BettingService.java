package com.bigleagues.bet;

import android.content.Context;
import android.util.Log;

import com.android.volley.AuthFailureError;
import com.android.volley.Request;
import com.android.volley.toolbox.JsonArrayRequest;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.StringRequest;
import com.bigleagues.Service;
import com.bigleagues.bet.model.Bet;
import com.bigleagues.bet.model.BettingLine;
import com.bigleagues.data.ApiEndpoints;
import com.bigleagues.data.StatusCode;
import com.bigleagues.data.VolleySingleton;

import org.json.JSONException;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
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
        Log.d("Volley Request", body.toString());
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

    private static Map<String, Double> parsePlayerStatLines(JSONObject json) {
        Map<String, Double> out = new HashMap<>();
        JSONObject nested = json.optJSONObject("playerStatLines");
        if (nested == null) {
            return out;
        }
        for (Iterator<String> it = nested.keys(); it.hasNext(); ) {
            String key = it.next();
            if (nested.isNull(key)) {
                continue;
            }
            double v = nested.optDouble(key, Double.NaN);
            if (!Double.isNaN(v)) {
                out.put(key, v);
            }
        }
        return out;
    }

    private static BettingLine parseBettingLine(JSONObject json) throws JSONException {
        long gameId = json.getLong("gameId");
        Double team1Spread = null;
        if (json.has("team1Spread") && !json.isNull("team1Spread")) {
            team1Spread = json.getDouble("team1Spread");
        }
        Integer team1MoneyLine = null;
        if (json.has("team1MoneyLine") && !json.isNull("team1MoneyLine")) {
            team1MoneyLine = json.getInt("team1MoneyLine");
        }
        Integer team2MoneyLine = null;
        if (json.has("team2MoneyLine") && !json.isNull("team2MoneyLine")) {
            team2MoneyLine = json.getInt("team2MoneyLine");
        }
        return new BettingLine(gameId, team1Spread, team1MoneyLine, team2MoneyLine, parsePlayerStatLines(json));
    }

    /**
     * Fetches betting lines for a game. The API returns a single JSON object
     * ({@code gameId}, spreads, money lines, {@code playerStatLines}), so this uses
     * {@link JsonObjectRequest} rather than {@link JsonArrayRequest}.
     */
    public void getBettingLines(long gameId, Callback<BettingLine> cb) {
        JsonObjectRequest req = new JsonObjectRequest(
                Request.Method.GET,
                ApiEndpoints.GET_BETTING_LINES_URL + gameId,
                null,
                response -> {
                    Log.d("Volley Response", response.toString());
                    try {
                        cb.onSuccess(parseBettingLine(response));
                    } catch (JSONException e) {
                        cb.onError(StatusCode.JSON_EXCEPTION.getCode(), "JSON Error in BettingService.getBettingLines()");
                    }
                },
                error -> {
                    Log.e("Volley Error", error.toString());
                    cb.onError(
                            error.networkResponse == null ? StatusCode.UNKNOWN.getCode() : error.networkResponse.statusCode,
                            parseError(error)
                    );
                }
        ) {
            @Override
            public Map<String, String> getHeaders() throws AuthFailureError {
                return authHeaders();
            }
        };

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

            boolean isPlayerBet = "PLAYER_STAT".equals(bet.getStatName()) || bet.getPlayerStatName() != null;
            if (isPlayerBet) {
                if (bet.getPlayerStatName() != null) {
                    body.put("statName", bet.getPlayerStatName());
                }
                if (bet.getPlayerStatDirection() != null) {
                    body.put("statDirection", bet.getPlayerStatDirection());
                }
            }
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

                    String betType = response.optString("betType", bet.getStatName());
                    long statId = response.optLong("statId", -1);
                    int amount = response.optInt("amount", bet.getAmount());
                    String status = response.optString("status", "PENDING");
                    long gameId = response.optLong("gameId", bet.getGameId());
                    long targetTeamId = response.optLong("targetTeamId", -1);
                    long targetPlayerId = response.optLong("targetPlayerId", -1);

                    String playerStatName = response.has("statName")
                            ? response.optString("statName", null)
                            : response.optString("statname", null);
                    String playerStatDirection = response.has("statDirection")
                            ? response.optString("statDirection", null)
                            : response.optString("statdirection", null);

                    Bet b;
                    if ("PLAYER_STAT".equals(betType) || playerStatName != null || playerStatDirection != null) {
                        b = new Bet(
                                response.optLong("betId", -1),
                                betType,
                                statId,
                                amount,
                                status,
                                gameId,
                                targetTeamId,
                                targetPlayerId,
                                playerStatName,
                                playerStatDirection
                        );
                    } else {
                        b = new Bet(
                                response.optLong("betId", -1),
                                betType,
                                statId,
                                amount,
                                status,
                                gameId,
                                targetTeamId,
                                targetPlayerId
                        );
                    }
                    cb.onSuccess(b);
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

                            long betId = json.optLong("betId", -1);
                            String betType = json.optString("betType", json.optString("statname", ""));
                            long statId = json.optLong("statId", -1);
                            int amount = json.optInt("amount", 0);
                            String status = json.optString("status", "PENDING");
                            long gameId = json.optLong("gameId", -1);
                            long teamId = json.optLong("teamId", json.optLong("targetTeamId", -1));
                            long playerId = json.optLong("playerId", json.optLong("targetPlayerId", -1));

                            String playerStatName = json.has("statName")
                                    ? json.optString("statName", null)
                                    : json.optString("statname", null);
                            String playerStatDirection = json.has("statDirection")
                                    ? json.optString("statDirection", null)
                                    : json.optString("statdirection", null);

                            Bet b;
                            if ("PLAYER_STAT".equals(betType) || playerStatName != null || playerStatDirection != null) {
                                b = new Bet(
                                        betId,
                                        betType,
                                        statId,
                                        amount,
                                        status,
                                        gameId,
                                        teamId,
                                        playerId,
                                        playerStatName,
                                        playerStatDirection
                                );
                            } else {
                                b = new Bet(
                                        betId,
                                        betType,
                                        statId,
                                        amount,
                                        status,
                                        gameId,
                                        teamId,
                                        playerId
                                );
                            }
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

    private static List<String> parseRequiredStatsArray(JSONArray arr) {
        List<String> required = new ArrayList<>();
        if (arr == null) {
            return required;
        }

        for (int i = 0; i < arr.length(); i++) {
            String s = arr.optString(i, "").trim();
            if (!s.isEmpty() && !required.contains(s)) {
                required.add(s);
            }
        }
        return required;
    }

    private static List<String> parseRequiredStatsObject(JSONObject obj) {
        List<String> required = new ArrayList<>();
        if (obj == null) {
            return required;
        }

        JSONArray direct = obj.optJSONArray("requiredStats");
        if (direct == null) {
            direct = obj.optJSONArray("required_stats");
        }
        if (direct == null) {
            direct = obj.optJSONArray("stats");
        }
        required.addAll(parseRequiredStatsArray(direct));

        return required;
    }

    /**
     * Fetches the list of stat names that must be submitted before a game can be settled/closed.
     */
    public void getRequiredStatsForGame(long gameId, Callback<List<String>> cb) {
        StringRequest req = new StringRequest(
                Request.Method.GET,
                ApiEndpoints.getGetRequiredStats(gameId),
                response -> {
                    Log.d("Volley Response", response);
                    try {
                        List<String> required;
                        String trimmed = response == null ? "" : response.trim();
                        if (trimmed.startsWith("[")) {
                            required = parseRequiredStatsArray(new JSONArray(trimmed));
                        } else if (trimmed.startsWith("{")) {
                            required = parseRequiredStatsObject(new JSONObject(trimmed));
                        } else {
                            cb.onError(StatusCode.JSON_EXCEPTION.getCode(), "Unexpected required stats response");
                            return;
                        }
                        cb.onSuccess(required);
                    } catch (JSONException e) {
                        cb.onError(StatusCode.JSON_EXCEPTION.getCode(), "JSON Error in BettingService.getRequiredStatsForGame()");
                    }
                },
                error -> {
                    Log.e("Volley Error", error.toString());
                    cb.onError(
                            error.networkResponse == null ? StatusCode.UNKNOWN.getCode() : error.networkResponse.statusCode,
                            parseError(error)
                    );
                }
        ) {
            @Override
            public Map<String, String> getHeaders() throws AuthFailureError {
                return authHeaders();
            }
        };

        VolleySingleton.getInstance(ctx).addToRequestQueue(req);
    }

    /**
     * Tells backend to settle all bets associated with this game.
     * POST path includes gameId and body repeats it for backend compatibility.
     */
    public void settleBetsForGame(long gameId, Callback<Void> cb) {
        if (gameId <= 0) {
            cb.onError(StatusCode.BAD_REQUEST.getCode(), "Invalid gameId for settle request");
            return;
        }

        JSONObject body = new JSONObject();
        try {
            body.put("gameId", gameId);
        } catch (JSONException e) {
            cb.onError(StatusCode.JSON_EXCEPTION.getCode(), "JSON Error in BettingService.settleBetsForGame() - body");
            return;
        }

        JsonObjectRequest req = new JsonObjectRequest(
                Request.Method.POST,
                ApiEndpoints.POST_SETTLE_BETS + gameId,
                body,
                response -> {
                    Log.d("Volley Response", response.toString());
                    cb.onSuccess(null);
                },
                error -> {
                    int statusCode = error.networkResponse == null
                            ? StatusCode.UNKNOWN.getCode()
                            : error.networkResponse.statusCode;
                    String message = parseError(error);

                    if (message == null || message.trim().isEmpty() || "Unknown error".equals(message)) {
                        if (statusCode == StatusCode.UNAUTHORIZED.getCode()) {
                            message = "Unauthorized while settling bets";
                        } else if (statusCode == StatusCode.FORBIDDEN.getCode()) {
                            message = "Forbidden while settling bets";
                        } else if (statusCode == StatusCode.NOT_FOUND.getCode()) {
                            message = "Game not found while settling bets";
                        } else if (statusCode == StatusCode.BAD_REQUEST.getCode()) {
                            message = "Bad request while settling bets";
                        } else {
                            message = "Network error while settling bets";
                        }
                    }

                    Log.e("Volley Error", "settleBetsForGame(" + gameId + ") failed with " + statusCode + ": " + message);
                    cb.onError(statusCode, message);
                }
        ) {
            @Override
            public Map<String, String> getHeaders() throws AuthFailureError {
                return authHeaders();
            }
        };

        VolleySingleton.getInstance(ctx).addToRequestQueue(req);
    }

}
