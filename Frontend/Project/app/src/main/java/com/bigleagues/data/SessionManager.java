package com.bigleagues.data;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;
import android.util.Log;

import com.android.volley.AuthFailureError;
import com.android.volley.Request;
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.StringRequest;

import org.json.JSONException;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Manager class for handling user session data using SharedPreferences.
 * Stores and retrieves information like access tokens, usernames, and user IDs.
 */
public class SessionManager {
    public interface RefreshCallback {
        void onSuccess(String accessToken);
        void onError(VolleyError error);
    }

    private static final String PREF_NAME = "big_leagues_session";
    private static final String KEY_IS_LOGGED_IN = "is_logged_in";
    private static final String KEY_ACCESS_TOKEN = "access_token";
    private static final String KEY_REFRESH_TOKEN = "refresh_token";
    private static final String KEY_USERNAME = "username";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_PERMISSIONS = "permissions";
    private static final String TAG = "SessionManager";
    private final Context appContext;
    private final SharedPreferences prefs;

    /**
     * Constructs a new SessionManager.
     * @param context The application context to access SharedPreferences.
     */
    public SessionManager(Context context) {
        appContext = context.getApplicationContext();
        prefs = appContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    /**
     * Save session information. Fields are updated only if they are not null.
     * @param accessToken The JWT access token.
     * @param refreshToken The JWT refresh token.
     * @param username The logged-in user's username.
     * @param userId The logged-in user's unique ID.
     */
    public void saveSession(String accessToken, String refreshToken, String username, Long userId) {
        saveSession(accessToken, refreshToken, username, userId, null);
    }

    /**
     * Save session information. Fields are updated only if they are not null.
     * @param accessToken The JWT access token.
     * @param refreshToken The JWT refresh token.
     * @param username The logged-in user's username.
     * @param userId The logged-in user's unique ID.
     * @param permissions The logged-in user's global permission bitmask.
     */
    public void saveSession(String accessToken, String refreshToken, String username, Long userId, Long permissions) {
        SharedPreferences.Editor editor = prefs.edit();
        editor.putBoolean(KEY_IS_LOGGED_IN, true);
        if (accessToken != null) {
            editor.putString(KEY_ACCESS_TOKEN, accessToken);
            Long tokenPermissions = parsePermissionsFromAccessToken(accessToken);
            if (tokenPermissions != null) {
                editor.putLong(KEY_PERMISSIONS, withBasicPermissions(tokenPermissions));
            }
        }
        if (refreshToken != null) {
            editor.putString(KEY_REFRESH_TOKEN, refreshToken);
        }
        if (username != null) {
            editor.putString(KEY_USERNAME, username);
        }
        if (userId != null) {
            editor.putLong(KEY_USER_ID, userId);
        }
        if (permissions != null) {
            editor.putLong(KEY_PERMISSIONS, withBasicPermissions(permissions));
        }
        editor.apply();
    }

    /**
     * Checks if a user is currently logged in.
     * @return True if the user is logged in and has an access token, false otherwise.
     */
    public boolean isLoggedIn() {
        return prefs.getBoolean(KEY_IS_LOGGED_IN, false)
                && getAccessToken() != null
                && !getAccessToken().isEmpty();
    }

    /**
     * Checks if a refresh token is available for requesting a new access token.
     * @return True if the session contains a non-empty refresh token.
     */
    public boolean hasRefreshToken() {
        String refreshToken = getRefreshToken();
        return refreshToken != null && !refreshToken.isEmpty();
    }

    /**
     * Replaces only the stored access token.
     * @param accessToken The new access token.
     */
    public void saveAccessToken(String accessToken) {
        if (accessToken == null || accessToken.isEmpty()) {
            return;
        }
        prefs.edit()
                .putBoolean(KEY_IS_LOGGED_IN, true)
                .putString(KEY_ACCESS_TOKEN, accessToken)
                .apply();
    }

    /** @return The stored access token, or null if not set. */
    public String getAccessToken() {
        return prefs.getString(KEY_ACCESS_TOKEN, null);
    }

    /** @return The stored refresh token, or null if not set. */
    public String getRefreshToken() {
        return prefs.getString(KEY_REFRESH_TOKEN, null);
    }

    /**
     * Requests a new access token from the refresh-token endpoint.
     * The request sends the refresh token in both the JSON body and Authorization
     * header so it can match either backend contract when the endpoint lands.
     * @param callback Callback invoked when refresh succeeds or fails.
     */
    public void refreshAccessToken(RefreshCallback callback) {
        String refreshToken = getRefreshToken();

        if (refreshToken == null || refreshToken.isEmpty()) {
            if (callback != null) {
                callback.onError(new AuthFailureError("Missing refresh token"));
            }
            return;
        }

        StringRequest request = new StringRequest(
                Request.Method.POST,
                ApiEndpoints.AUTH_REFRESH_TOKEN_URL,
                new Response.Listener<String>() {
                    @Override
                    public void onResponse(String response) {
                        String accessToken = parseAccessToken(response);
                        String nextRefreshToken = parseRefreshToken(response);

                        if (accessToken == null || accessToken.isEmpty()) {
                            Log.w(TAG, "Refresh response did not contain an access token");
                            if (callback != null) {
                                callback.onError(new AuthFailureError("Missing access token in refresh response"));
                            }
                            return;
                        }

                        saveSession(accessToken, nextRefreshToken, null, null);
                        if (callback != null) {
                            callback.onSuccess(accessToken);
                        }
                    }
                },
                new Response.ErrorListener() {
                    @Override
                    public void onErrorResponse(VolleyError error) {
                        if (callback != null) {
                            callback.onError(error);
                        }
                    }
                }
        ) {
            @Override
            public Map<String, String> getHeaders() throws AuthFailureError {
                Map<String, String> headers = new HashMap<>();
                headers.put("Authorization", "Bearer " + refreshToken);
                headers.put("Content-Type", "application/json");
                return headers;
            }

            @Override
            public byte[] getBody() throws AuthFailureError {
                JSONObject body = new JSONObject();
                try {
                    body.put("refreshToken", refreshToken);
                } catch (JSONException e) {
                    throw new AuthFailureError("Failed to build refresh request", e);
                }
                return body.toString().getBytes(StandardCharsets.UTF_8);
            }
        };

        VolleySingleton.getInstance(appContext).addToRequestQueue(request);
    }

    /** @return The stored username, or null if not set. */
    public String getUsername() {
        return prefs.getString(KEY_USERNAME, null);
    }

    /** @return The stored user ID, or -1 if not set. */
    public Long getUserId() {
        return prefs.getLong(KEY_USER_ID, -1L);
    }

    /** @return The stored permission bitmask, or 0 if not set. */
    public Long getPermissions() {
        if (!prefs.getBoolean(KEY_IS_LOGGED_IN, false)) {
            return 0L;
        }
        return withBasicPermissions(prefs.getLong(KEY_PERMISSIONS, 0L));
    }

    /** @return True if the stored permissions include any requested role, or ADMIN. */
    public boolean hasPermission(PermissionBits.Role... roles) {
        long permissions = getPermissions();
        long admin = 1L << PermissionBits.Role.ADMIN.ordinal();
        if ((permissions & admin) != 0) {
            return true;
        }

        long required = PermissionBits.requires(roles);
        return (permissions & required) != 0;
    }

    /**
     * Clears all session data from SharedPreferences, effectively logging the user out.
     */
    public void clearSession() {
        prefs.edit().clear().apply();
    }

    /** Extracts an access token from a JSON auth response. */
    public static String parseAccessToken(JSONObject response) {
        if (response == null) {
            return null;
        }

        String token = firstNonEmpty(
                response.optString("accessToken", null),
                response.optString("access_token", null),
                response.optString("token", null)
        );
        Log.d("AUTH", "accessToken is : " + token);
        return token;
    }

    /**
     * Extracts an access token from either a JSON auth response or a legacy plain
     * token response.
     * @param response The raw response body.
     * @return The access token, or null if none is present.
     */
    public static String parseAccessToken(String response) {
        if (response == null) {
            return null;
        }

        String trimmed = response.trim();
        if (trimmed.isEmpty()) {
            return null;
        }

        if (!trimmed.startsWith("{")) {
            return trimmed;
        }

        try {
            return parseAccessToken(new JSONObject(trimmed));
        } catch (JSONException e) {
            Log.w(TAG, "Failed to parse access token response", e);
            return null;
        }
    }

    /**
     * Extracts a refresh token from a JSON auth response.
     * @param response The raw response body.
     * @return The refresh token, or null if none is present.
     */
    public static String parseRefreshToken(String response) {
        if (response == null || !response.trim().startsWith("{")) {
            return null;
        }

        try {
            return parseRefreshToken(new JSONObject(response));
        } catch (JSONException e) {
            Log.w(TAG, "Failed to parse refresh token response", e);
            return null;
        }
    }

    /**
     * Extracts a refresh token from a JSON auth response.
     * @param response The JSON response body.
     * @return The refresh token, or null if none is present.
     */
    public static String parseRefreshToken(JSONObject response) {
        if (response == null) {
            return null;
        }

        return firstNonEmpty(
                response.optString("refreshToken", null),
                response.optString("refresh_token", null)
        );
    }

    /** Extracts a permission bitmask from the access token's scope claim. */
    public static Long parsePermissionsFromAccessToken(String accessToken) {
        if (accessToken == null || accessToken.trim().isEmpty()) {
            return null;
        }

        String[] parts = accessToken.split("\\.");
        if (parts.length < 2) {
            return null;
        }

        try {
            byte[] payload = Base64.decode(parts[1], Base64.URL_SAFE | Base64.NO_WRAP | Base64.NO_PADDING);
            JSONObject payloadJson = new JSONObject(new String(payload, StandardCharsets.UTF_8));
            if (payloadJson.has("scope")) {
                return payloadJson.optLong("scope", 0L);
            }
        } catch (IllegalArgumentException | JSONException e) {
            Log.w(TAG, "Failed to parse permission scope from access token", e);
        }
        return null;
    }

    private static String firstNonEmpty(String... values) {
        for (String value : values) {
            if (value != null && !value.isEmpty() && !"null".equalsIgnoreCase(value)) {
                return value;
            }
        }
        return null;
    }

    private static long withBasicPermissions(long permissions) {
        return permissions | PermissionBits.BASIC_PERMISSIONS;
    }
}
