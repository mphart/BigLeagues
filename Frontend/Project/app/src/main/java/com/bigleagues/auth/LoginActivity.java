package com.bigleagues.auth;

import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.util.Base64;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Toast;

import com.android.volley.AuthFailureError;
import com.android.volley.Request;
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.JsonObjectRequest;
import com.bigleagues.HomeActivity;
import com.bigleagues.R;
import com.bigleagues.data.SessionManager;
import com.bigleagues.data.ApiEndpoints;
import com.bigleagues.data.VolleySingleton;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public class LoginActivity extends AppCompatActivity {

    private Button submitBtn, forgotPassword;
    private CheckBox showPasswordCheck;
    private EditText usernameText, passwordText;
    private SessionManager sessionManager;
    private boolean refreshAttempted;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login); // Set the UI layout

        sessionManager = new SessionManager(this);

        usernameText = findViewById(R.id.usernameEditText);
        passwordText = findViewById(R.id.passwordEditText);
        submitBtn = findViewById(R.id.submitButton);
        showPasswordCheck = findViewById(R.id.showPasswordCheckBox);

        submitBtn.setOnClickListener(new View.OnClickListener(){
            @Override
            public void onClick(View view) {
                submitForm(
                        usernameText.getText().toString(),
                        passwordText.getText().toString()
                );
            }
        });

        showPasswordCheck.setOnCheckedChangeListener((buttonView, isChecked) -> {
            int cursorPosition = passwordText.getSelectionStart();
            if (isChecked) {
                passwordText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
            } else {
                passwordText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
            }
            passwordText.setSelection(Math.max(0, cursorPosition));
        });

    }

    @Override
    protected void onStart() {
        super.onStart();
        tryRestoreSessionAndNavigate();
    }

    protected void submitForm(String usr, String pswd){
        if(!validateFields(usr, pswd)){
            return;
        }

        JsonObjectRequest loginRequest = new JsonObjectRequest(
                Request.Method.GET,
                ApiEndpoints.AUTH_TOKEN_URL,
                null,
                new Response.Listener<JSONObject>() {
                    @Override
                    public void onResponse(JSONObject response) {
                        // Log the response for debugging purposes
                        Log.d("Volley Response", response.toString());

                        // store the token in session manager
                        String accessToken = SessionManager.parseAccessToken(response);
                        String refreshToken = SessionManager.parseRefreshToken(response);
                        Log.d("AUTH", "refreshToken is : " + refreshToken);

                        if (accessToken == null || accessToken.isEmpty()) {
                            Toast.makeText(getApplicationContext(), "Login response did not include a token", Toast.LENGTH_LONG).show();
                            return;
                        }

                        sessionManager.saveSession(accessToken, refreshToken, null, null);

                        getUserFromToken(accessToken);
                    }
                },
                new Response.ErrorListener() {
                    @Override
                    public void onErrorResponse(VolleyError error) {
                        // Log the error details
                        Log.e("Volley Error", error.toString());
                        Toast.makeText(
                                getApplicationContext(),
                                getLoginErrorMessage(error),
                                Toast.LENGTH_LONG
                        ).show();

                    }
                }
        ) {
            @Override
            public Map<String, String> getHeaders() {
                Map<String, String> headers = new HashMap<>();
                String credentials = usr + ":" + pswd;
                String basicAuth = "Basic " + Base64.encodeToString(
                        credentials.getBytes(StandardCharsets.UTF_8),
                        Base64.NO_WRAP
                );
                headers.put("Authorization", basicAuth);
                return headers;
            }
        };

        // Adding request to the Volley request queue
        VolleySingleton.getInstance(getApplicationContext()).addToRequestQueue(loginRequest);
    }

    protected void getUserFromToken(String token){
        // send request
        JsonObjectRequest req = new JsonObjectRequest(
                Request.Method.GET,
                ApiEndpoints.AUTH_USER_URL,
                null,
                new Response.Listener<JSONObject>(){
                    @Override
                    public void onResponse(JSONObject response) {
                        Log.d("Volley Response", response.toString());

                        Long userId = response.optLong("id", -1L);
                        String username = response.optString("username", "");
                        Long permissions = response.has("permissions") ? response.optLong("permissions", 0L) : null;

                        sessionManager.saveSession(null, null, username, userId, permissions);

                        launchHomeAndFinish();
                    }
                },
                new Response.ErrorListener(){
                    @Override
                    public void onErrorResponse(VolleyError error) {
                        Log.e("Volley Error", error.toString());
                        if (shouldClearSession(error)) {
                            if (refreshAttempted) {
                                sessionManager.clearSession();
                            } else {
                                refreshTokenThenGetUser();
                            }
                        }
                    }
                }
        ) {
            @Override
            public Map<String, String> getHeaders() throws AuthFailureError {
                // Define headers
                HashMap<String, String> headers = new HashMap<>();
                headers.put("Authorization", "Bearer ".concat(token));
                headers.put("Content-Type", "application/json");
                return headers;
            }
        };

        // Adding request to the Volley request queue
        VolleySingleton.getInstance(getApplicationContext()).addToRequestQueue(req);
    }

    private boolean validateFields(String identity, String password){
        boolean emptyField = false;
        if(identity.isEmpty()){
            emptyField = true;
        }
        if(password.isEmpty()){
            emptyField = true;
        }

        if(emptyField) Toast.makeText(getApplicationContext(), "Please fill all fields", Toast.LENGTH_LONG).show();
        return !emptyField;
    }

    private void tryRestoreSessionAndNavigate() {
        if (!sessionManager.isLoggedIn()) {
            refreshTokenThenGetUser();
            return;
        }
        String token = sessionManager.getAccessToken();
        getUserFromToken(token);
    }

    private void refreshTokenThenGetUser() {
        if (!sessionManager.hasRefreshToken()) {
            return;
        }

        refreshAttempted = true;
        sessionManager.refreshAccessToken(new SessionManager.RefreshCallback() {
            @Override
            public void onSuccess(String accessToken) {
                getUserFromToken(accessToken);
            }

            @Override
            public void onError(VolleyError error) {
                sessionManager.clearSession();
            }
        });
    }

    private void launchHomeAndFinish() {
        Intent intent = new Intent(LoginActivity.this, HomeActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private boolean shouldClearSession(VolleyError error) {
        if (error == null || error.networkResponse == null) {
            return false;
        }
        int statusCode = error.networkResponse.statusCode;
        return statusCode == 401 || statusCode == 403;
    }

    private String getLoginErrorMessage(VolleyError error) {
        if (error == null || error.networkResponse == null) {
            return "Unable to log in. Check your connection and try again.";
        }

        int statusCode = error.networkResponse.statusCode;
        if (statusCode == 400 || statusCode == 401 || statusCode == 403) {
            return "Invalid username or password.";
        }

        return "Login failed. Please try again.";
    }
}
