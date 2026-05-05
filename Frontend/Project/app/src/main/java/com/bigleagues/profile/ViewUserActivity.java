package com.bigleagues.profile;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.android.volley.AuthFailureError;
import com.android.volley.Request;
import com.android.volley.toolbox.JsonObjectRequest;
import com.bigleagues.AdminActivity;
import com.bigleagues.R;
import com.bigleagues.Service;
import com.bigleagues.WelcomeActivity;
import com.bigleagues.bet.BettingService;
import com.bigleagues.bet.ui.ViewBetActivity;
import com.bigleagues.data.ApiEndpoints;
import com.bigleagues.data.PermissionBits;
import com.bigleagues.data.SessionManager;
import com.bigleagues.data.VolleySingleton;
import com.bigleagues.navigation.BottomNavHelper;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class ViewUserActivity extends AppCompatActivity {
    private SessionManager sessionManager;
    private BettingService bettingService;
    private TextView tvUsername, tvUserId, tvEmail, balanceTxt;
    private EditText addBalanceAmountEdt;
    private Button btnEditProfile, btnAdminTools, btnLogout, addBalanceBtn, viewBetsBtn;
    private View bettingCard;

    private static String formatBalance(double amount) {
        return String.format(Locale.US, "$%.2f", amount);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_view_user);

        sessionManager = new SessionManager(this);
        bettingService = new BettingService(this);
        bindViews();
        renderSessionProfile();
        loadUserProfile();
        setupClickListeners();
        applyPermissionVisibility();
        BottomNavHelper.setup(this, BottomNavHelper.TAB_PROFILE);
    }

    @Override
    protected void onResume() {
        super.onResume();
        applyPermissionVisibility();
        if (sessionManager.hasPermission(PermissionBits.Role.BET)) {
            loadBalance();
        }
    }

    private void bindViews() {
        tvUsername = findViewById(R.id.tvViewUsername);
        tvUserId = findViewById(R.id.tvViewUserId);
        tvEmail = findViewById(R.id.tvViewEmail);
        bettingCard = findViewById(R.id.card_profile_betting);
        balanceTxt = findViewById(R.id.txt_balance);
        addBalanceAmountEdt = findViewById(R.id.edt_add_balance_amount);
        addBalanceBtn = findViewById(R.id.btn_add_balance);
        viewBetsBtn = findViewById(R.id.btn_view_bets);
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
                    if (sessionManager.hasPermission(PermissionBits.Role.BET)) {
                        loadBalance();
                    }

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
        addBalanceBtn.setOnClickListener(v -> addFunds());
        viewBetsBtn.setOnClickListener(v -> startActivity(new Intent(this, ViewBetActivity.class)));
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
        bettingCard.setVisibility(sessionManager.hasPermission(PermissionBits.Role.BET) ? View.VISIBLE : View.GONE);
    }

    private void loadBalance() {
        bettingService.getUserBalance(new Service.Callback<Double>() {
            @Override
            public void onSuccess(Double data) {
                balanceTxt.setText(formatBalance(data));
            }

            @Override
            public void onError(int statusCode, String message) {
                balanceTxt.setText("$0.00");
                Toast.makeText(ViewUserActivity.this,
                        message != null && !message.isEmpty() ? message : "Could not load balance",
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void addFunds() {
        String raw = addBalanceAmountEdt.getText().toString().trim();
        if (raw.isEmpty()) {
            Toast.makeText(this, "Enter an amount to add", Toast.LENGTH_SHORT).show();
            return;
        }
        double amount;
        try {
            amount = Double.parseDouble(raw);
        } catch (NumberFormatException ex) {
            Toast.makeText(this, "Invalid amount", Toast.LENGTH_SHORT).show();
            return;
        }
        if (amount <= 0) {
            Toast.makeText(this, "Amount must be greater than zero", Toast.LENGTH_SHORT).show();
            return;
        }
        bettingService.increaseUserBalance(amount, new Service.Callback<Double>() {
            @Override
            public void onSuccess(Double data) {
                balanceTxt.setText(formatBalance(data));
                addBalanceAmountEdt.setText("");
                Toast.makeText(ViewUserActivity.this, "Balance updated", Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onError(int statusCode, String message) {
                Toast.makeText(ViewUserActivity.this,
                        message != null && !message.isEmpty() ? message : "Could not add funds",
                        Toast.LENGTH_LONG).show();
            }
        });
    }
}
