package com.bigleagues.league;

import android.content.Context;
import android.net.Uri;
import android.util.Log;

import com.android.volley.AuthFailureError;
import com.android.volley.Request;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.StringRequest;
import com.bigleagues.data.SessionManager;
import com.bigleagues.data.VolleySingleton;
import com.bigleagues.data.ApiEndpoints;
import com.bigleagues.league.model.League;
import com.bigleagues.league.model.User;
import com.google.gson.Gson;

import org.json.JSONException;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Service class for handling all league-related API requests.
 * Provides methods for fetching, creating, updating, and deleting league information.
 */
public class LeagueService {

    /**
     * Generic callback interface for league API operations.
     * @param <T> The type of data returned on success.
     */
    public interface Callback<T> {
        /**
         * Called when the API request is successful.
         * @param data The result data from the request.
         */
        void onSuccess(T data);

        /**
         * Called when the API request fails.
         * @param statusCode The HTTP status code of the error, or -1 for network errors.
         * @param message A descriptive error message.
         */
        void onError(int statusCode, String message);
    }

    private final Context ctx;
    private final SessionManager session;
    private final Gson gson = new Gson();

    /**
     * Constructs a new LeagueService.
     * @param ctx The context used to access system services and app-specific storage.
     */
    public LeagueService(Context ctx) {
        this.ctx = ctx.getApplicationContext();
        this.session = new SessionManager(this.ctx);
    }

    /**
     * Generates authentication headers including the Bearer token.
     * @return A map containing the Authorization and Content-Type headers.
     * @throws AuthFailureError If the access token is missing from the session.
     */
    private Map<String, String> authHeaders() throws AuthFailureError {
        String token = session.getAccessToken();

        if (token == null || token.isEmpty()) {
            throw new AuthFailureError("Missing token");
        }

        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer " + token);
        headers.put("Content-Type", "application/json");

        return headers;
    }

    /**
     * Converts a {@link League} object into a {@link JSONObject} for API requests.
     * @param league The league object to convert.
     * @return A JSON object containing league data.
     * @throws JSONException If there is an error during JSON construction.
     */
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
            body.put("rules", new org.json.JSONArray(league.rules));
        }

        return body;
    }

    /* ---------------- GET LEAGUE ---------------- */

    /**
     * Fetches a league by its unique identifier.
     * @param id The ID of the league to retrieve.
     * @param cb Callback to handle success or error.
     */
    public void getLeague(long id, Callback<League> cb) {

        String url = ApiEndpoints.leagueById(id);

        JsonObjectRequest request = new JsonObjectRequest(
                Request.Method.GET,
                url,
                null,
                response -> {
                    League league = gson.fromJson(response.toString(), League.class);
                    if (league != null) {
                        String commissionerUsername = response.optString("commissionerUsername", null);
                        if (commissionerUsername != null && !commissionerUsername.isEmpty()) {
                            if (league.commissioner == null) {
                                league.commissioner = new User();
                            }
                            league.commissioner.username = commissionerUsername;
                        }
                    }
                    Log.d("GET", "Body: " + response.toString());
                    Log.d("GET", "League: " + (league != null ? league.toString() : "null"));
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

    /**
     * Creates a new league.
     * @param dto The league data to create.
     * @param cb Callback to handle the response containing the new league ID.
     */
    public void createLeague(League dto, Callback<Long> cb) {
        String url = ApiEndpoints.BASE_URL + ApiEndpoints.PORT + ApiEndpoints.LEAGUE;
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

    /* ---------------- LEAGUE MEMBERS ---------------- */

    /**
     * Adds a user as a member of a league.
     * Backend route: POST /league/{leagueId}/member?userId={id}&permission={permission}
     * @param leagueId The league to join.
     * @param userId The user ID joining the league.
     * @param permission Permission enum expected by backend (OWNER|MEMBER|REF).
     * @param cb Callback to handle completion.
     */
    public void addLeagueMember(long leagueId, long userId, String permission, Callback<Void> cb) {
        String baseUrl = ApiEndpoints.BASE_URL + ApiEndpoints.PORT + ApiEndpoints.LEAGUE + "/" + leagueId + "/member";
        String url = Uri.parse(baseUrl).buildUpon()
                .appendQueryParameter("userId", String.valueOf(userId))
                .appendQueryParameter("permission", permission)
                .build()
                .toString();

        StringRequest request = new StringRequest(
                Request.Method.POST,
                url,
                response -> cb.onSuccess(null),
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

    /**
     * Updates an existing league.
     * @param id The ID of the league to update.
     * @param dto The new league data.
     * @param cb Callback to handle the updated league data.
     */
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

    /**
     * Deletes a league by its ID.
     * @param id The ID of the league to delete.
     * @param cb Callback to handle the deleted league data or error.
     */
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

    /**
     * Utility method to extract a meaningful error message from Volley errors.
     * @param error The VolleyError object.
     * @return A string containing the error message or raw error body.
     */
    private String parseError(com.android.volley.VolleyError error) {

        if (error.networkResponse != null && error.networkResponse.data != null) {
            return new String(error.networkResponse.data, StandardCharsets.UTF_8);
        }

        if (error.networkResponse != null) {
            return "Request failed (HTTP " + error.networkResponse.statusCode + ")";
        }

        if (error.getMessage() != null) {
            return error.getMessage();
        }

        return "Unknown error";
    }
}
