package com.bigleagues.profile;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.android.volley.AuthFailureError;
import com.android.volley.Request;
import com.android.volley.toolbox.JsonObjectRequest;
import com.bigleagues.AdminActivity;
import com.bigleagues.WelcomeActivity;
import com.bigleagues.R;
import com.bigleagues.data.ApiEndpoints;
import com.bigleagues.data.PermissionBits;
import com.bigleagues.data.SessionManager;
import com.bigleagues.data.VolleySingleton;
import com.bigleagues.navigation.BottomNavHelper;

import java.util.HashMap;
import java.util.Map;

public class ViewUserActivity extends AppCompatActivity {
    private SessionManager sessionManager;
    private TextView tvUsername, tvUserId, tvEmail;
    private Button btnEditProfile, btnAdminTools, btnLogout;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_view_user);

        sessionManager = new SessionManager(this);
        bindViews();
        renderSessionProfile();
        loadUserProfile();
        setupClickListeners();
        applyPermissionVisibility();
        BottomNavHelper.setup(this, BottomNavHelper.TAB_PROFILE);
    }

    private void bindViews() {
        tvUsername = findViewById(R.id.tvViewUsername);
        tvUserId = findViewById(R.id.tvViewUserId);
        tvEmail = findViewById(R.id.tvViewEmail);
        btnEditProfile = findViewById(R.id.btnEditProfile);
        btnAdminTools = findViewById(R.id.btnProfileAdminTools);
        btnLogout = findViewById(R.id.btnProfileLogout);
    }

    private void renderSessionProfile() {
        String username = sessionManager.getUsername();
        Long userId = sessionManager.getUserId();

        tvUsername.setText(username == null || username.isEmpty() ? "Username unavailable" : username);
        tvUserId.setText(userId != null && userId >= 0 ? "User ID: " + userId : "User ID unavailable");
        tvEmail.setText("Email unavailable");
    }

    private void loadUserProfile() {
        JsonObjectRequest request = new JsonObjectRequest(
                Request.Method.GET,
                ApiEndpoints.AUTH_USER_URL,
                null,
                response -> {
                    Long userId = response.optLong("id", -1L);
                    String username = response.optString("username", "");
                    String email = response.optString("email", "");
                    Long permissions = response.has("permissions") ? response.optLong("permissions", 0L) : null;

                    if (!username.isEmpty() || userId >= 0) {
                        sessionManager.saveSession(null, null, username.isEmpty() ? null : username, userId >= 0 ? userId : null, permissions);
                    }
                    applyPermissionVisibility();

                    tvUsername.setText(username.isEmpty() ? "Username unavailable" : username);
                    tvUserId.setText(userId >= 0 ? "User ID: " + userId : "User ID unavailable");
                    tvEmail.setText(email.isEmpty() ? "Email unavailable" : email);
                },
                error -> Toast.makeText(this, "Unable to refresh profile", Toast.LENGTH_SHORT).show()
        ) {
            @Override
            public Map<String, String> getHeaders() throws AuthFailureError {
                HashMap<String, String> headers = new HashMap<>();
                String token = sessionManager.getAccessToken();
                if (token != null) {
                    headers.put("Authorization", "Bearer " + token);
                }
                headers.put("Content-Type", "application/json");
                return headers;
            }
        };

        VolleySingleton.getInstance(getApplicationContext()).addToRequestQueue(request);
    }

    private void setupClickListeners() {
        btnEditProfile.setOnClickListener(v -> startActivity(new Intent(this, EditUserActivity.class)));
        btnAdminTools.setOnClickListener(v -> startActivity(new Intent(this, AdminActivity.class)));
        btnLogout.setOnClickListener(v -> {
            sessionManager.clearSession();
            Intent intent = new Intent(this, WelcomeActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });
    }

    private void applyPermissionVisibility() {
        btnAdminTools.setVisibility(sessionManager.hasPermission(PermissionBits.Role.ADMIN) ? View.VISIBLE : View.GONE);
    }
}
