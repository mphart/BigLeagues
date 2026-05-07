package com.bigleagues.team;

import android.content.Context;
import android.util.Log;

import com.android.volley.AuthFailureError;
import com.android.volley.Request;
import com.android.volley.toolbox.JsonArrayRequest;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.StringRequest;
import com.bigleagues.data.ApiEndpoints;
import com.bigleagues.data.SessionManager;
import com.bigleagues.data.VolleySingleton;
import com.bigleagues.league.model.User;
import com.bigleagues.team.model.Team;
import com.google.gson.Gson;

import org.json.JSONException;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Service class for handling team-related API requests.
 */
public class TeamService {

    /**
     * Generic callback interface for team API operations.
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
     * Constructs a new TeamService.
     * @param ctx The context used to access app-specific storage.
     */
    public TeamService(Context ctx) {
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
     * Builds the backend request body for creating a team.
     * @param teamName The team name.
     * @param sport The team sport.
     * @param leagueId The league ID this team belongs to.
     * @return A JSON object containing teamName, sport, and leagueId.
     * @throws JSONException If there is an error during JSON construction.
     */
    private JSONObject createTeamBody(String teamName, String sport, long leagueId) throws JSONException {
        JSONObject body = new JSONObject();
        body.put("teamName", teamName);
        body.put("sport", sport);
        body.put("leagueId", leagueId);
        return body;
    }

    /**
     * Builds the backend request body for updating a team.
     * @param teamName The updated team name, or null to leave unchanged.
     * @param sport The updated sport, or null to leave unchanged.
     * @return A JSON object containing only the provided editable fields.
     * @throws JSONException If there is an error during JSON construction.
     */
    private JSONObject updateTeamBody(String teamName, String sport) throws JSONException {
        JSONObject body = new JSONObject();
        if (teamName != null) body.put("teamName", teamName);
        if (sport != null) body.put("sport", sport);
        return body;
    }

    /**
     * Builds the backend request body for adding a member to a team.
     * @param userId The user to add.
     * @param permissions Permission bitmask expected by the backend.
     * @return A JSON object containing userId and permissions.
     * @throws JSONException If there is an error during JSON construction.
     */
    private JSONObject addTeamMemberBody(long userId, Long permissions) throws JSONException {
        JSONObject body = new JSONObject();
        body.put("userId", userId);
        body.put("permissions", permissions);
        return body;
    }

    /**
     * Creates a new team.
     * @param teamName The team name.
     * @param sport The team sport.
     * @param leagueId The league ID this team belongs to.
     * @param cb Callback to handle the created team.
     */
    public void createTeam(String teamName, String sport, long leagueId, Callback<Team> cb) {
        String url = ApiEndpoints.BASE_URL + ApiEndpoints.PORT + ApiEndpoints.TEAM;

        JSONObject body;
        try {
            body = createTeamBody(teamName, sport, leagueId);
        } catch (JSONException e) {
            cb.onError(-1, "JSON error: " + e.getMessage());
            return;
        }

        JsonObjectRequest request = new JsonObjectRequest(
                Request.Method.POST,
                url,
                body,
                response -> {
                    Team team = gson.fromJson(response.toString(), Team.class);
                    Log.d("TEAM_CREATE", "Team: " + team);
                    cb.onSuccess(team);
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

    /**
     * Fetches a team by name.
     * @param teamName The team name path parameter.
     * @param cb Callback to handle the fetched team.
     */
    public void getTeamByName(String teamName, Callback<Team> cb) {
        String url = ApiEndpoints.teamByName(teamName);

        JsonObjectRequest request = new JsonObjectRequest(
                Request.Method.GET,
                url,
                null,
                response -> {
                    Team team = gson.fromJson(response.toString(), Team.class);
                    Log.d("TEAM_GET", "Team: " + team);
                    cb.onSuccess(team);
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

    /**
     * Fetches a team by ID.
     * Backend route: GET /team/{id}
     * @param teamId The team ID path parameter.
     * @param cb Callback to handle the fetched team.
     */
    public void getTeam(long teamId, Callback<Team> cb) {
        String url = ApiEndpoints.teamById(teamId);

        JsonObjectRequest request = new JsonObjectRequest(
                Request.Method.GET,
                url,
                null,
                response -> {
                    Team team = gson.fromJson(response.toString(), Team.class);
                    Log.d("TEAM_GET", "Team: " + team);
                    cb.onSuccess(team);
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

    /**
     * Fetches teams the authenticated user belongs to.
     * Backend route: GET /me/teams
     * @param cb Callback to handle the user's teams.
     */
    public void getMyTeams(Callback<List<Team>> cb) {
        JsonArrayRequest request = new JsonArrayRequest(
                Request.Method.GET,
                ApiEndpoints.myTeams(),
                null,
                response -> {
                    List<Team> teams = new ArrayList<>();
                    for (int i = 0; i < response.length(); i++) {
                        JSONObject obj = response.optJSONObject(i);
                        if (obj == null) {
                            continue;
                        }
                        Team team = gson.fromJson(obj.toString(), Team.class);
                        if (team != null) {
                            teams.add(team);
                        }
                    }
                    cb.onSuccess(teams);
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

    /**
     * Fetches all teams in a specific league.
     * Backend route: GET /league/{leagueId}/teams
     * @param leagueId League ID path parameter.
     * @param cb Callback to handle the league teams list.
     */
    public void getLeagueTeams(long leagueId, Callback<List<Team>> cb) {
        JsonArrayRequest request = new JsonArrayRequest(
                Request.Method.GET,
                ApiEndpoints.leagueTeams(leagueId),
                null,
                response -> {
                    List<Team> teams = new ArrayList<>();
                    for (int i = 0; i < response.length(); i++) {
                        JSONObject obj = response.optJSONObject(i);
                        if (obj == null) {
                            continue;
                        }
                        Team team = gson.fromJson(obj.toString(), Team.class);
                        if (team != null) {
                            teams.add(team);
                        }
                    }
                    cb.onSuccess(teams);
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

    /**
     * Updates an existing team's editable fields.
     * @param teamId The ID of the team to update.
     * @param teamName The updated team name, or null to leave unchanged.
     * @param sport The updated sport, or null to leave unchanged.
     * @param cb Callback to handle the updated team.
     */
    public void updateTeam(long teamId, String teamName, String sport, Callback<Team> cb) {
        String url = ApiEndpoints.teamById(teamId);

        JSONObject body;
        try {
            body = updateTeamBody(teamName, sport);
        } catch (JSONException e) {
            cb.onError(-1, "JSON error: " + e.getMessage());
            return;
        }

        JsonObjectRequest request = new JsonObjectRequest(
                Request.Method.PUT,
                url,
                body,
                response -> {
                    Team team = gson.fromJson(response.toString(), Team.class);
                    Log.d("TEAM_UPDATE", "Team: " + team);
                    cb.onSuccess(team);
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

    /**
     * Deletes a team by ID.
     * @param teamId The ID of the team to delete.
     * @param cb Callback to handle completion.
     */
    public void deleteTeam(long teamId, Callback<Void> cb) {
        String url = ApiEndpoints.teamById(teamId);

        StringRequest request = new StringRequest(
                Request.Method.DELETE,
                url,
                response -> {
                    Log.d("TEAM_DELETE", "Deleted team ID: " + teamId);
                    cb.onSuccess(null);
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

    /**
     * Adds a user as a member of a team.
     * Backend route: POST /team/{teamId}/member
     * Body: {"userId": <id>, "permissions": <permission bitmask>}
     * @param teamId The team ID.
     * @param userId The user ID to add.
     * @param permissions Team permission bitmask expected by backend.
     * @param cb Callback to handle completion.
     */
    public void addTeamMember(long teamId, long userId, Long permissions, Callback<Void> cb) {
        String url = ApiEndpoints.BASE_URL + ApiEndpoints.PORT + ApiEndpoints.TEAM + "/" + teamId + "/member";

        JSONObject body;
        try {
            body = addTeamMemberBody(userId, permissions);
        } catch (JSONException e) {
            cb.onError(-1, "JSON error: " + e.getMessage());
            return;
        }

        JsonObjectRequest request = new JsonObjectRequest(
                Request.Method.POST,
                url,
                body,
                response -> {
                    Log.d("TEAM_MEMBER_ADD", "Added user " + userId + " to team " + teamId);
                    cb.onSuccess(null);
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

    /**
     * Fetches all members of a team.
     * Backend route: GET /team/{teamId}/members
     * @param teamId The team ID.
     * @param cb Callback to handle the list of members.
     */
    public void getTeamMembers(long teamId, Callback<List<User>> cb) {
        String url = ApiEndpoints.teamMembersById(teamId);

        JsonArrayRequest request = new JsonArrayRequest(
                Request.Method.GET,
                url,
                null,
                response -> {
                    List<User> users = new ArrayList<>();
                    for (int i = 0; i < response.length(); i++) {
                        JSONObject obj = response.optJSONObject(i);
                        if (obj == null) {
                            continue;
                        }
                        User user = gson.fromJson(obj.toString(), User.class);
                        if (user != null) {
                            users.add(user);
                        }
                    }
                    Log.d("TEAM_MEMBERS_GET", "teamId=" + teamId + " count=" + users.size());
                    cb.onSuccess(users);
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

    /**
     * Utility method to extract a meaningful error message from Volley errors.
     * @param error The VolleyError object.
     * @return A string containing the error message or raw error body.
     */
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
