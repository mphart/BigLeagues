package com.bigleagues.auth;

import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import com.android.volley.AuthFailureError;
import com.android.volley.Request;
import com.android.volley.toolbox.JsonObjectRequest;
import com.bigleagues.data.ApiEndpoints;
import com.bigleagues.data.PermissionBits;
import com.bigleagues.profile.EditUserActivity;
import com.bigleagues.R;
import com.bigleagues.data.VolleySingleton;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

/**
 * Activity for user registration.
 * Allows new users to create an account by providing their details such as username,
 * email, name, location, and password.
 */
public class SignupActivity extends AppCompatActivity {
    // UI Components
    private Button createAcBtn, loginAcBtn;
    private EditText usernameText, emailText, fNameText, lNameText, zipcodeText, passText, repeatPassText;
    private Spinner stateDrop;
    private static final Long BASIC_PERMISSIONS = PermissionBits.requires(
            PermissionBits.Role.LIST_LEAGUES,
            PermissionBits.Role.JOIN_LEAGUE,
            PermissionBits.Role.CREATE_LEAGUE,
            PermissionBits.Role.MODIFY_LEAGUE,
            PermissionBits.Role.AI_CHAT,
            PermissionBits.Role.MODIFY_TEAM,
            PermissionBits.Role.VIEW_TEAM,
            PermissionBits.Role.CREATE_TEAM,
            PermissionBits.Role.DELETE_STAT,
            PermissionBits.Role.CREATE_STREAM,
            PermissionBits.Role.VIEW_LEAGUE_RULES,
            PermissionBits.Role.VIEW_REQUIRED_STATS
    );


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_signup);

        // Initializing UI components
        createAcBtn = findViewById(R.id.signup_create_btn);
        loginAcBtn = findViewById(R.id.signup_login_btn);
        usernameText = findViewById(R.id.signup_username_edt);
        emailText = findViewById(R.id.signup_email_edt);
        fNameText = findViewById(R.id.signup_fname_edt);
        lNameText = findViewById(R.id.signup_lname_edt);
        zipcodeText = findViewById(R.id.signup_zipcode_edt);
        passText = findViewById(R.id.signup_password_edt);
        repeatPassText = findViewById(R.id.signup_confirm_edt);
        stateDrop = findViewById(R.id.signup_state_drop);

        String[] states = {
                "Select a state",
                "Alabama", "Alaska", "Arizona", "Arkansas", "California",
                "Colorado", "Connecticut", "Delaware", "Florida", "Georgia",
                "Hawaii", "Idaho", "Illinois", "Indiana", "Iowa",
                "Kansas", "Kentucky", "Louisiana", "Maine", "Maryland",
                "Massachusetts", "Michigan", "Minnesota", "Mississippi", "Missouri",
                "Montana", "Nebraska", "Nevada", "New Hampshire", "New Jersey",
                "New Mexico", "New York", "North Carolina", "North Dakota", "Ohio",
                "Oklahoma", "Oregon", "Pennsylvania", "Rhode Island", "South Carolina",
                "South Dakota", "Tennessee", "Texas", "Utah", "Vermont",
                "Virginia", "Washington", "West Virginia", "Wisconsin", "Wyoming"
        };
        ArrayAdapter<String> stateAdapter =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_spinner_item,
                        states
                );
        stateAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        stateDrop.setAdapter(stateAdapter);

        createAcBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Input validation
                if(usernameText.getText().toString().trim().isEmpty() ||
                   emailText.getText().toString().trim().isEmpty() ||
                   fNameText.getText().toString().trim().isEmpty() ||
                   lNameText.getText().toString().trim().isEmpty() ||
                   zipcodeText.getText().toString().trim().isEmpty() ||
                   stateDrop.getSelectedItemPosition() == 0 ||
                   passText.getText().toString().trim().isEmpty() ||
                   repeatPassText.getText().toString().trim().isEmpty())
                {
                    Toast.makeText(getApplicationContext(),
                            "Complete all Fields",
                            Toast.LENGTH_SHORT).show();
                    return;
                }
                if (!passText.getText().toString().trim().equals(repeatPassText.getText().toString().trim()))
                {
                    Toast.makeText(getApplicationContext(),
                            "Passwords must match",
                            Toast.LENGTH_SHORT).show();
                    return;
                }
                if (!zipcodeText.getText().toString().trim().matches("\\d{5}")) {
                    Toast.makeText(getApplicationContext(),
                            "Enter a valid 5-digit zipcode",
                            Toast.LENGTH_SHORT).show();
                    return;
                }

                sendSignup();
            }
        });

        loginAcBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Navigate back to Login
                startActivity(new Intent(SignupActivity.this, LoginActivity.class));
            }
        });
    }

    /**
     * Collects user data from input fields and sends a POST request to the server to create a new account.
     * Uses Volley for the network request.
     */
    private void sendSignup() {
        JSONObject body = new JSONObject();
        try {
            String first = fNameText.getText().toString().trim();
            String last = lNameText.getText().toString().trim();
            String fullName = (first + " " + last).trim();

            body.put("username", usernameText.getText().toString().trim());
            body.put("name", fullName);
            body.put("email", emailText.getText().toString().trim());
            body.put("state", stateDrop.getSelectedItem().toString());
            body.put("password", passText.getText().toString());
            body.put("permissions", BASIC_PERMISSIONS);

            int zipcode = Integer.parseInt(zipcodeText.getText().toString().trim());
            body.put("zipcode", zipcode);

        } catch (JSONException e) {
            e.printStackTrace();
            return;
        }

        JsonObjectRequest req = new JsonObjectRequest(
                Request.Method.POST,
                ApiEndpoints.URL_SIGNUP,
                body,
                response -> {
                    // Navigate to LoginActivity on success
                    startActivity(new Intent(SignupActivity.this, LoginActivity.class));
                    Toast.makeText(this, "Signup success!", Toast.LENGTH_SHORT).show();
                    Log.d("VOLLEY_SUCCESS", response.toString());
                },
                error -> {
                    // Handle signup errors
                    if (error.networkResponse != null) {
                        int statusCode = error.networkResponse.statusCode;
                        Log.e("VOLLEY_ERROR", "Status Code: " + statusCode);

                        if (error.networkResponse.data != null) {
                            String responseBody = new String(error.networkResponse.data);
                            Log.e("VOLLEY_ERROR", "Response Body: " + responseBody);
                        }
                    } else {
                        Log.e("VOLLEY_ERROR", "Network error: " + error.toString());
                    }
                })
            {
                @Override
                public Map<String, String> getHeaders() throws AuthFailureError {
                    HashMap<String, String> headers = new HashMap<>();
                    headers.put("Content-Type", "application/json");
                    return headers;
                }
            };

        // Adding request to the Volley request queue
        VolleySingleton.getInstance(getApplicationContext()).addToRequestQueue(req);
    }
}
