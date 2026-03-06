package com.bigleagues.profile;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.android.volley.AuthFailureError;
import com.android.volley.Request;
import com.android.volley.toolbox.JsonObjectRequest;
import com.bigleagues.HomeActivity;
import com.bigleagues.MainActivity;
import com.bigleagues.R;
import com.bigleagues.data.VolleySingleton;
import com.bigleagues.league.LeagueService;
import com.bigleagues.league.model.League;
import com.bigleagues.league.ui.LeagueActivity;

import org.json.JSONException;
import org.json.JSONObject;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public class EditUserActivity  extends AppCompatActivity {
    private EditText usernameEdt, emailEdt, newpswdEdt, oldpswdEdt;
    private Button updateAcBtn, deleteAcBtn, cancelBtn;
    private static final String URL_UPDATE = "http://coms-3090-020.class.las.iastate.edu:8080/user";
    private static final String URL_DEL = "http://coms-3090-020.class.las.iastate.edu:8080/user/";

    @Override
    protected void onCreate(Bundle savedInstanceState){
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_user);

        usernameEdt = findViewById(R.id.edt_profile_username);
        emailEdt = findViewById(R.id.edt_profile_email);
        newpswdEdt = findViewById(R.id.edt_profile_newpswd);
        oldpswdEdt = findViewById(R.id.edt_profile_oldpswd);
        updateAcBtn = findViewById(R.id.edituser_update_btn);
        deleteAcBtn = findViewById(R.id.edituser_delete_btn);
        cancelBtn = findViewById(R.id.edituser_cancel_btn);

        deleteAcBtn.setOnClickListener(v -> {
            new AlertDialog.Builder(this)
                    .setTitle("Delete Account")
                    .setMessage("Are you sure you want to delete your account?")
                    .setPositiveButton("Delete", (dialog, which) -> {
                        SharedPreferences prefs = getSharedPreferences("app", MODE_PRIVATE);
                        String username = prefs.getString("username", "");
                        sendDelUser(username);
                    })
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
                body, // no body for this DELETE
                response -> {
                    // Success JSON: {"message":"Account deleted successfully"}
                    Log.d("UPDATE_SUCCESS", "Response: " + response.toString());

                    String msg = response.optString("message", "User updated!");
                    Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
                    SharedPreferences.Editor editor = getSharedPreferences("app", MODE_PRIVATE).edit();
                    editor.putString("username", usernameEdt.getText().toString());
                    editor.apply();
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
                // Define headers if needed
                HashMap<String, String> headers = new HashMap<>();

                SharedPreferences prefs = getSharedPreferences("app", MODE_PRIVATE);
                String token = prefs.getString("token", "abcd");
                headers.put("Authorization", "Bearer ".concat(token));

                headers.put("Content-Type", "application/json");
                return headers;
            }};

        VolleySingleton.getInstance(getApplicationContext()).addToRequestQueue(request);
    }

    private void sendDelUser(String username){
        String safeUsername = Uri.encode(username.trim());
        String url = URL_DEL + safeUsername;

        JsonObjectRequest request = new JsonObjectRequest(
                Request.Method.DELETE,
                url,
                null, // no body for this DELETE
                response -> {
                    // Success JSON: {"message":"Account deleted successfully"}
                    Log.d("DELETE_SUCCESS", "Response: " + response.toString());

                    String msg = response.optString("message", "User deleted!");
                    Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
                    startActivity(new Intent(EditUserActivity.this, MainActivity.class));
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

                        if (status == 404) {
                            try {
                                JSONObject obj = new JSONObject(body);
                                String msg = obj.optString("message", "Username doesn't exist");
                                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
                            } catch (Exception e) {
                                Toast.makeText(this, "Username doesn't exist", Toast.LENGTH_SHORT).show();
                            }
                            return;
                        }

                        Toast.makeText(this, "Delete failed (HTTP " + status + ")", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, "Network error", Toast.LENGTH_SHORT).show();
                    }
                }
        );

        VolleySingleton.getInstance(getApplicationContext()).addToRequestQueue(request);
    }
}
