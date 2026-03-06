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
import com.bigleagues.profile.EditUserActivity;
import com.bigleagues.R;
import com.bigleagues.data.VolleySingleton;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

public class SignupActivity extends AppCompatActivity {

    /*
    This is all the code from the activity I am leaving it just for reference.
    When Implementing this make sure to update this and it's layout xml.
     */

    // UI Components
    private Button createAcBtn, loginAcBtn;
    private EditText usernameText, emailText, fNameText, lNameText, zipcodeText, passText, repeatPassText;
    private Spinner stateDrop;

    // API URL to fetch JSON object data
    private static final String URL_SIGNUP = "http://coms-3090-020.class.las.iastate.edu:8080/users";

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
                startActivity(new Intent(SignupActivity.this, LoginActivity.class));
            }
        });
    }

    /**
     * Method to make a JSON object request using the Volley library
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

            int zipcode = Integer.parseInt(zipcodeText.getText().toString().trim());
            body.put("zipcode", zipcode);

        } catch (JSONException e) {
            e.printStackTrace();
            return;
        }

        JsonObjectRequest req = new JsonObjectRequest(
                Request.Method.POST,
                URL_SIGNUP,
                body,
                response -> {
                    startActivity(new Intent(SignupActivity.this, LoginActivity.class));
                    Toast.makeText(this, "Signup success!", Toast.LENGTH_SHORT).show();
                    Log.d("VOLLEY_SUCCESS", response.toString());
                },
                error -> {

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
                    // Define headers if needed
                    HashMap<String, String> headers = new HashMap<>();
                    // Example headers (uncomment if needed)
                    // headers.put("Authorization", "Bearer YOUR_ACCESS_TOKEN");
                    // headers.put("Content-Type", "application/json");
                    return headers;
                }
            };

        // Adding request to the Volley request queue
        VolleySingleton.getInstance(getApplicationContext()).addToRequestQueue(req);
    }
}
