package com.bigleagues.league;

import static android.content.Context.MODE_PRIVATE;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import com.android.volley.AuthFailureError;
import com.android.volley.Request;
import com.android.volley.toolbox.JsonObjectRequest;
import com.bigleagues.data.VolleySingleton;
import com.bigleagues.data.ApiEndpoints;
import com.bigleagues.league.model.League;
import com.google.gson.Gson;

import org.json.JSONException;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public class LeagueService {

    public interface Callback<T> {
        void onSuccess(T data);
        void onError(int statusCode, String message);
    }

    private final Context ctx;
    //private final SessionManager session; // TODO: need to implement this or use Mason's shared prefs
    private final Gson gson = new Gson();

    public LeagueService(Context ctx) {
        this.ctx = ctx.getApplicationContext();
        //this.session = new SessionManager(this.ctx);
    }

    private Map<String, String> authHeaders() throws AuthFailureError {
        //String token = session.getToken();
        SharedPreferences prefs = ctx.getSharedPreferences("app", MODE_PRIVATE);
        String token = prefs.getString("token", "abcd");

        if (token == null || token.isEmpty()) {
            throw new AuthFailureError("Missing token");
        }

        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer " + token);
        headers.put("Content-Type", "application/json");

        return headers;
    }
    private JSONObject leagueWriteBody(League league) throws JSONException {
        JSONObject body = new JSONObject();

        body.put("name", league.name);
        body.put("sport", league.sport);
        body.put("state", league.state);
        body.put("zipcode", league.zipcode);

        Long commissionerId = league.getCommissionerId();
        if (commissionerId != null) {
            body.put("commissionerId", commissionerId);
        }

        if (league.location != null) body.put("location", league.location);
        if (league.season != null) body.put("season", league.season);
        if (league.teamCount != null) body.put("teamCount", league.teamCount);
        if (league.memberCount != null) body.put("memberCount", league.memberCount);
        if (league.createdAt != null) body.put("createdAt", league.createdAt);

        if (league.teamIds != null) {
            body.put("teamIds", new org.json.JSONArray(league.teamIds));
        }

        if (league.rules != null) {
            body.put("rules", new JSONObject(gson.toJson(league.rules)));
        }

        return body;
    }

    /* ---------------- GET LEAGUE ---------------- */

    public void getLeague(long id, Callback<League> cb) {

        String url = ApiEndpoints.leagueById(id);

        JsonObjectRequest request = new JsonObjectRequest(
                Request.Method.GET,
                url,
                null,
                response -> {
                    League league = gson.fromJson(response.toString(), League.class);
                    Log.d("GET", "Body: " + response.toString());
                    Log.d("GET", "League: " + league.toString());
                    cb.onSuccess(league);
                },
                error -> cb.onError(
                        error.networkResponse != null ? error.networkResponse.statusCode : -1,
                        parseError(error)
                )
        ) {
            @Override
            public Map<String, String> getHeaders() throws AuthFailureError {
                return authHeaders();
            }
        };

        VolleySingleton.getInstance(ctx).addToRequestQueue(request);
    }

    /* ---------------- CREATE LEAGUE ---------------- */

    public void createLeague(League dto, Callback<Long> cb) {
        String url = ApiEndpoints.BASE_URL + ApiEndpoints.LEAGUE;
        Log.d("CREATE", "Url: " + url);

        JSONObject body;
        try {
            body = leagueWriteBody(dto);
            Log.d("CREATE", "Body: " + body.toString());
        } catch (JSONException e) {
            cb.onError(-1, "JSON error: " + e.getMessage());
            return;
        }

        JsonObjectRequest request = new JsonObjectRequest(
                Request.Method.POST,
                url,
                body,
                response -> {
                    Long id = response.optLong("id", -1);

                    if (id == -1) {
                        cb.onError(-1, "Missing league ID in response");
                        return;
                    }
                    cb.onSuccess(id);
                },
                error -> cb.onError(
                        error.networkResponse != null ? error.networkResponse.statusCode : -1,
                        parseError(error)
                )
        ) {
            @Override
            public Map<String, String> getHeaders() throws AuthFailureError {
                return authHeaders();
            }
        };

        VolleySingleton.getInstance(ctx).addToRequestQueue(request);
    }

    /* ---------------- PUT LEAGUE ---------------- */

    public void putLeague(long id, League dto, Callback<League> cb) {
        String url = ApiEndpoints.leagueById(id);

        JSONObject body;
        try {
            body = leagueWriteBody(dto);
        } catch (JSONException e) {
            cb.onError(-1, "JSON error: " + e.getMessage());
            return;
        }

        JsonObjectRequest request = new JsonObjectRequest(
                Request.Method.PUT,
                url,
                body,
                response -> {
                    League league = gson.fromJson(response.toString(), League.class);
                    cb.onSuccess(league);
                },
                error -> cb.onError(
                        error.networkResponse != null ? error.networkResponse.statusCode : -1,
                        parseError(error)
                )
        ) {
            @Override
            public Map<String, String> getHeaders() throws AuthFailureError {
                return authHeaders();
            }
        };

        VolleySingleton.getInstance(ctx).addToRequestQueue(request);
    }

    /* ---------------- DELETE LEAGUE ---------------- */

    public void deleteLeague(long id, Callback<League> cb) {

        String url = ApiEndpoints.leagueById(id);

        JsonObjectRequest request = new JsonObjectRequest(
                Request.Method.DELETE,
                url,
                null,
                response -> {
                    League league = gson.fromJson(response.toString(), League.class);
                    cb.onSuccess(league);
                },
                error -> cb.onError(
                        error.networkResponse != null ? error.networkResponse.statusCode : -1,
                        parseError(error)
                )
        ) {
            @Override
            public Map<String, String> getHeaders() throws AuthFailureError {
                return authHeaders();
            }
        };

        VolleySingleton.getInstance(ctx).addToRequestQueue(request);
    }

    /* ---------------- ERROR PARSER ---------------- */

    private String parseError(com.android.volley.VolleyError error) {

        if (error.networkResponse != null && error.networkResponse.data != null) {
            return new String(error.networkResponse.data, StandardCharsets.UTF_8);
        }

        if (error.getMessage() != null) {
            return error.getMessage();
        }

        return "Unknown error";
    }
}