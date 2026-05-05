package com.bigleagues.profile;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import com.bigleagues.base.BaseAuthenticatedActivity;

import com.android.volley.AuthFailureError;
import com.android.volley.Request;
import com.android.volley.toolbox.JsonObjectRequest;
import com.bigleagues.R;
import com.bigleagues.WelcomeActivity;
import com.bigleagues.data.ApiEndpoints;
import com.bigleagues.data.SessionManager;
import com.bigleagues.data.VolleySingleton;

import org.json.JSONException;
import org.json.JSONObject;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Activity for editing user profile information such as username, email, and password.
 * It also provides functionality to delete the user account.
 */
public class EditUserActivity  extends BaseAuthenticatedActivity {
    private EditText usernameEdt, emailEdt, newpswdEdt, oldpswdEdt;
    private Button updateAcBtn, deleteAcBtn, cancelBtn;
    private SessionManager sessionManager;
    private static final String URL_UPDATE = ApiEndpoints.AUTH_USER_URL;

    @Override
    protected void onCreate(Bundle savedInstanceState){
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_user);

        sessionManager = new SessionManager(this);

        usernameEdt = findViewById(R.id.edt_profile_username);
        emailEdt = findViewById(R.id.edt_profile_email);
        newpswdEdt = findViewById(R.id.edt_profile_newpswd);
        oldpswdEdt = findViewById(R.id.edt_profile_oldpswd);
        updateAcBtn = findViewById(R.id.edituser_update_btn);
        deleteAcBtn = findViewById(R.id.edituser_delete_btn);
        cancelBtn = findViewById(R.id.edituser_cancel_btn);

        prefillFromSession();
        loadCurrentUser();

        deleteAcBtn.setOnClickListener(v -> {
            new AlertDialog.Builder(this)
                    .setTitle("Delete Account")
                    .setMessage("Are you sure you want to delete your account?")
                    .setPositiveButton("Delete", (dialog, which) -> sendDelUser())
                    .setNegativeButton("Cancel", null)
                    .show();
        });

        updateAcBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sendUpdateUser();
            }
        });

        cancelBtn.setOnClickListener(v -> finish());

    }

    private void prefillFromSession() {
        String username = sessionManager.getUsername();
        if (username != null && !username.trim().isEmpty()) {
            usernameEdt.setText(username);
        }
        newpswdEdt.setText("");
        oldpswdEdt.setText("");
    }

    private void loadCurrentUser() {
        JsonObjectRequest request = new JsonObjectRequest(
                Request.Method.GET,
                ApiEndpoints.AUTH_USER_URL,
                null,
                response -> {
                    Long userId = response.optLong("id", -1L);
                    String username = response.optString("username", "");
                    String email = response.optString("email", "");
                    Long permissions = response.has("permissions") ? response.optLong("permissions", 0L) : null;

                    if (!username.trim().isEmpty()) {
                        usernameEdt.setText(username);
                    }
                    if (!email.trim().isEmpty()) {
                        emailEdt.setText(email);
                    }

                    if (!username.trim().isEmpty() || userId >= 0) {
                        sessionManager.saveSession(null, null, username.trim().isEmpty() ? null : username, userId >= 0 ? userId : null, permissions);
                    }
                },
                error -> Toast.makeText(this, "Unable to refresh profile info", Toast.LENGTH_SHORT).show()
        ) {
            @Override
            public Map<String, String> getHeaders() throws AuthFailureError {
                return authHeaders();
            }
        };

        VolleySingleton.getInstance(getApplicationContext()).addToRequestQueue(request);
    }

    /**
     * Collects data from input fields and sends a PUT request to update user profile information.
     */
    private void sendUpdateUser(){
        JSONObject body = new JSONObject();
        try{
            if(usernameEdt.getText().length() > 0){
                body.put("username", usernameEdt.getText());
            }
            if(emailEdt.getText().length() > 0){
                body.put("email", emailEdt.getText());
            }
            if(newpswdEdt.getText().length() > 0){
                body.put("password", newpswdEdt.getText());
                body.put("currentPassword", oldpswdEdt.getText());
            }
        }catch(JSONException e){
            System.err.println(e);
        }
        String url = URL_UPDATE;

        JsonObjectRequest request = new JsonObjectRequest(
                Request.Method.PUT,
                url,
                body,
                response -> {
                    Log.d("UPDATE_SUCCESS", "Response: " + response.toString());

                    String msg = response.optString("message", "User updated!");
                    Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
                    
                    String newUsername = usernameEdt.getText().toString();
                    sessionManager.saveSession(null, null, newUsername, null);
                    
                    finish();
                },
                error -> {
                    Log.e("UPDATE_ERROR", "Error: " + error.toString());

                    if (error.networkResponse != null) {
                        int status = error.networkResponse.statusCode;
                        Log.e("UPDATE_ERROR", "Status: " + status);

                        String res = "";
                        if (error.networkResponse.data != null) {
                            res = new String(error.networkResponse.data, StandardCharsets.UTF_8);
                            Log.e("UPDATE_ERROR", "Body: " + res);
                        }

                        if (status == 404) {
                            try {
                                JSONObject obj = new JSONObject(res);
                                String msg = obj.optString("message", "Username doesn't exist");
                                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
                            } catch (Exception e) {
                                Toast.makeText(this, "Username doesn't exist", Toast.LENGTH_SHORT).show();
                            }
                            return;
                        }

                        Toast.makeText(this, "Update failed (HTTP " + status + ")", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, "Network error", Toast.LENGTH_SHORT).show();
                    }
                }
        ){
            @Override
            public Map<String, String> getHeaders() throws AuthFailureError {
                HashMap<String, String> headers = new HashMap<>();
                String token = sessionManager.getAccessToken();
                if (token != null) {
                    headers.put("Authorization", "Bearer " + token);
                }
                headers.put("Content-Type", "application/json");
                return headers;
            }};

        VolleySingleton.getInstance(getApplicationContext()).addToRequestQueue(request);
    }

    /**
     * Sends a DELETE request to remove the currently authenticated user account.
     */
    private void sendDelUser(){
        String token = sessionManager.getAccessToken();
        if (token == null || token.trim().isEmpty()) {
            Toast.makeText(this, "Cannot delete: please sign in again", Toast.LENGTH_SHORT).show();
            return;
        }

        JsonObjectRequest request = new JsonObjectRequest(
                Request.Method.DELETE,
                ApiEndpoints.AUTH_USER_URL,
                null,
                response -> {
                    Log.d("DELETE_SUCCESS", "Response: " + response.toString());

                    String msg = response.optString("message", "Account deleted successfully");
                    Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
                    
                    sessionManager.clearSession();
                    
                    startActivity(new Intent(EditUserActivity.this, WelcomeActivity.class));
                    finishAffinity();
                },
                error -> {
                    Log.e("DELETE_ERROR", "Error: " + error.toString());

                    if (error.networkResponse != null) {
                        int status = error.networkResponse.statusCode;
                        Log.e("DELETE_ERROR", "Status: " + status);

                        String body = "";
                        if (error.networkResponse.data != null) {
                            body = new String(error.networkResponse.data, StandardCharsets.UTF_8);
                            Log.e("DELETE_ERROR", "Body: " + body);
                        }

                        if (status == 401) {
                            Toast.makeText(this, "Session expired. Please sign in again.", Toast.LENGTH_SHORT).show();
                            sessionManager.clearSession();
                            startActivity(new Intent(EditUserActivity.this, WelcomeActivity.class));
                            finishAffinity();
                            return;
                        }

                        if (status == 404) {
                            try {
                                JSONObject obj = new JSONObject(body);
                                String msg = obj.optString("message", "User not found");
                                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
                            } catch (Exception e) {
                                Toast.makeText(this, "User not found", Toast.LENGTH_SHORT).show();
                            }
                            return;
                        }

                        Toast.makeText(this, "Delete failed (HTTP " + status + ")", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, "Network error", Toast.LENGTH_SHORT).show();
                    }
                }
        ) {
            @Override
            public Map<String, String> getHeaders() throws AuthFailureError {
                HashMap<String, String> headers = new HashMap<>();
                headers.put("Authorization", "Bearer " + token.trim());
                headers.put("Content-Type", "application/json");
                return headers;
            }
        };

        VolleySingleton.getInstance(getApplicationContext()).addToRequestQueue(request);
    }

    private HashMap<String, String> authHeaders() {
        HashMap<String, String> headers = new HashMap<>();
        String token = sessionManager.getAccessToken();
        if (token != null) {
            headers.put("Authorization", "Bearer " + token);
        }
        headers.put("Content-Type", "application/json");
        return headers;
    }
}
