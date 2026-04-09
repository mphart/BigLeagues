package com.bigleagues.data;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Manager class for handling user session data using SharedPreferences.
 * Stores and retrieves information like access tokens, usernames, and user IDs.
 */
public class SessionManager {
    private static final String PREF_NAME = "big_leagues_session";
    private static final String KEY_IS_LOGGED_IN = "is_logged_in";
    private static final String KEY_ACCESS_TOKEN = "access_token";
    private static final String KEY_REFRESH_TOKEN = "refresh_token";
    private static final String KEY_USERNAME = "username";
    private static final String KEY_USER_ID = "user_id";
    private final SharedPreferences prefs;

    /**
     * Constructs a new SessionManager.
     * @param context The application context to access SharedPreferences.
     */
    public SessionManager(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    /**
     * Save session information. Fields are updated only if they are not null.
     * @param accessToken The JWT access token.
     * @param refreshToken The JWT refresh token.
     * @param username The logged-in user's username.
     * @param userId The logged-in user's unique ID.
     */
    public void saveSession(String accessToken, String refreshToken, String username, Long userId) {
        SharedPreferences.Editor editor = prefs.edit();
        editor.putBoolean(KEY_IS_LOGGED_IN, true);
        if (accessToken != null) {
            editor.putString(KEY_ACCESS_TOKEN, accessToken);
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

    /** @return The stored access token, or null if not set. */
    public String getAccessToken() {
        return prefs.getString(KEY_ACCESS_TOKEN, null);
    }

    /** @return The stored refresh token, or null if not set. */
    public String getRefreshToken() {
        return prefs.getString(KEY_REFRESH_TOKEN, null);
    }

    /** @return The stored username, or null if not set. */
    public String getUsername() {
        return prefs.getString(KEY_USERNAME, null);
    }

    /** @return The stored user ID, or -1 if not set. */
    public Long getUserId() {
        return prefs.getLong(KEY_USER_ID, -1L);
    }

    /**
     * Clears all session data from SharedPreferences, effectively logging the user out.
     */
    public void clearSession() {
        prefs.edit().clear().apply();
    }
}