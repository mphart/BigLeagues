package com.bigleagues;

import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;

import com.android.volley.AuthFailureError;
import com.android.volley.Request;
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.JsonObjectRequest;
import com.bigleagues.auth.LoginActivity;
import com.bigleagues.auth.SignupActivity;
import com.bigleagues.data.ApiEndpoints;
import com.bigleagues.data.SessionManager;
import com.bigleagues.data.VolleySingleton;
import com.bigleagues.team.TeamService;

import org.json.JSONObject;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class WelcomeActivity extends AppCompatActivity implements View.OnClickListener {

    private Button loginBtn, signupBtn;
    private SessionManager sessionManager;
    private boolean refreshAttempted;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_welcome);

        sessionManager = new SessionManager(this);
        loginBtn = findViewById(R.id.btnWelcomeLogin);
        signupBtn = findViewById(R.id.btnWelcomeSignup);

        loginBtn.setOnClickListener(this);
        signupBtn.setOnClickListener(this);

        tryRestoreSessionAndNavigate();
    }

    @Override
    public void onClick(View v) {
        int id = v.getId();
        if (id == R.id.btnWelcomeLogin) {
            startActivity(new Intent(WelcomeActivity.this, LoginActivity.class));
        } else if (id == R.id.btnWelcomeSignup) {
            startActivity(new Intent(WelcomeActivity.this, SignupActivity.class));
        }
    }

    private void tryRestoreSessionAndNavigate() {
        if (!sessionManager.isLoggedIn()) {
            refreshTokenThenNavigate();
            return;
        }

        String token = sessionManager.getAccessToken();
        getUserAndNavigate(token);
    }

    private void getUserAndNavigate(String token) {
        JsonObjectRequest req = new JsonObjectRequest(
                Request.Method.GET,
                ApiEndpoints.AUTH_USER_URL,
                null,
                new Response.Listener<JSONObject>() {
                    @Override
                    public void onResponse(JSONObject response) {
                        Long userId = response.optLong("id", -1L);
                        String username = response.optString("username", "");
                        sessionManager.saveSession(null, null, username, userId);
                        launchHomeAndFinish();
                    }
                },
                new Response.ErrorListener() {
                    @Override
                    public void onErrorResponse(VolleyError error) {
                        Log.w("WelcomeActivity", "Session restore failed", error);
                        if (shouldClearSession(error)) {
                            if (refreshAttempted) {
                                sessionManager.clearSession();
                            } else {
                                refreshTokenThenNavigate();
                            }
                        }
                    }
                }
        ) {
            @Override
            public Map<String, String> getHeaders() throws AuthFailureError {
                HashMap<String, String> headers = new HashMap<>();
                headers.put("Authorization", "Bearer ".concat(token));
                headers.put("Content-Type", "application/json");
                return headers;
            }
        };

        VolleySingleton.getInstance(getApplicationContext()).addToRequestQueue(req);
    }

    private void refreshTokenThenNavigate() {
        if (!sessionManager.hasRefreshToken()) {
            return;
        }

        refreshAttempted = true;
        sessionManager.refreshAccessToken(new SessionManager.RefreshCallback() {
            @Override
            public void onSuccess(String accessToken) {
                getUserAndNavigate(accessToken);
            }

            @Override
            public void onError(VolleyError error) {
                sessionManager.clearSession();
            }
        });
    }

    private boolean shouldClearSession(VolleyError error) {
        if (error == null || error.networkResponse == null) {
            return false;
        }
        int statusCode = error.networkResponse.statusCode;
        return statusCode == 401 || statusCode == 403;
    }

    private void launchHomeAndFinish() {
        Intent intent = new Intent(WelcomeActivity.this, HomeActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
