package com.bigleagues.league;

import android.content.Context;
import android.util.Log;

import com.android.volley.AuthFailureError;
import com.android.volley.Request;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.StringRequest;
import com.bigleagues.data.ApiEndpoints;
import com.bigleagues.data.SessionManager;
import com.bigleagues.data.VolleySingleton;
import com.bigleagues.league.model.LeagueRule;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import org.json.JSONException;
import org.json.JSONObject;

import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Service class for managing league rules via the backend API.
 */
public class RuleService {
    /**
     * Generic callback interface for rule API operations.
     * @param <T> The type returned on success.
     */
    public interface Callback<T> {
        void onSuccess(T data);
        void onError(int statusCode, String message);
    }

    private final Context ctx;
    private final SessionManager session;
    private final Gson gson = new Gson();

    public RuleService(Context ctx) {
        this.ctx = ctx.getApplicationContext();
        this.session = new SessionManager(this.ctx);
    }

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

    private JSONObject ruleBody(String ruleText) throws JSONException {
        JSONObject body = new JSONObject();
        body.put("rule", ruleText);
        return body;
    }

    public void getLeagueRules(long leagueId, Callback<List<LeagueRule>> cb) {
        String url = ApiEndpoints.leagueRules(leagueId);

        StringRequest request = new StringRequest(
                Request.Method.GET,
                url,
                response -> {
                    try {
                        Type listType = new TypeToken<List<LeagueRule>>() {}.getType();
                        List<LeagueRule> rules = gson.fromJson(response, listType);
                        if (rules == null) {
                            rules = Collections.emptyList();
                        }
                        Log.d("RULE_GET", "Fetched " + rules.size() + " rules");
                        cb.onSuccess(rules);
                    } catch (Throwable t) {
                        Log.e("RULE_GET", "Failed to parse rules payload", t);
                        cb.onError(-1, "Invalid rules response");
                    }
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

    public void createLeagueRule(long leagueId, String ruleText, Callback<LeagueRule> cb) {
        String url = ApiEndpoints.leagueRule(leagueId);

        JSONObject body;
        try {
            body = ruleBody(ruleText);
        } catch (JSONException e) {
            cb.onError(-1, "JSON error: " + e.getMessage());
            return;
        }

        JsonObjectRequest request = new JsonObjectRequest(
                Request.Method.POST,
                url,
                body,
                response -> {
                    LeagueRule rule = gson.fromJson(response.toString(), LeagueRule.class);
                    Log.d("RULE_CREATE", "Created rule: " + rule.id);
                    cb.onSuccess(rule);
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

    public void updateLeagueRule(long leagueId, long ruleId, String ruleText, Callback<LeagueRule> cb) {
        String url = ApiEndpoints.leagueRuleById(leagueId, ruleId);

        String payload;
        try {
            payload = ruleBody(ruleText).toString();
        } catch (JSONException e) {
            cb.onError(-1, "JSON error: " + e.getMessage());
            return;
        }

        StringRequest request = new StringRequest(
                Request.Method.PUT,
                url,
                response -> {
                    LeagueRule rule = new LeagueRule();
                    rule.id = ruleId;
                    rule.rule = ruleText;

                    if (response != null && !response.trim().isEmpty()) {
                        try {
                            LeagueRule parsed = gson.fromJson(response, LeagueRule.class);
                            if (parsed != null) {
                                if (parsed.id != null) {
                                    rule.id = parsed.id;
                                }
                                if (parsed.rule != null && !parsed.rule.isEmpty()) {
                                    rule.rule = parsed.rule;
                                }
                            }
                        } catch (Throwable t) {
                            Log.w("RULE_UPDATE", "Update succeeded with non-JSON response body");
                        }
                    }

                    Log.d("RULE_UPDATE", "Updated rule: " + rule.id);
                    cb.onSuccess(rule);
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

            @Override
            public String getBodyContentType() {
                return "application/json; charset=utf-8";
            }

            @Override
            public byte[] getBody() {
                return payload.getBytes(StandardCharsets.UTF_8);
            }
        };

        VolleySingleton.getInstance(ctx).addToRequestQueue(request);
    }

    public void deleteLeagueRule(long leagueId, long ruleId, Callback<Void> cb) {
        String url = ApiEndpoints.leagueRuleById(leagueId, ruleId);

        StringRequest request = new StringRequest(
                Request.Method.DELETE,
                url,
                response -> {
                    Log.d("RULE_DELETE", "Deleted rule: " + ruleId);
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
