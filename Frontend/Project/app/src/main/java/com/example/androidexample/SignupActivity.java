package com.example.androidexample;

import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;

import com.android.volley.AuthFailureError;
import com.android.volley.Request;
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.JsonObjectRequest;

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
    private EditText usernameText, passText, repeatPassText;
    private Spinner stateDrop;

    // API URL to fetch JSON object data
    private static final String URL_JSON_OBJECT = "https://jsonplaceholder.typicode.com/users/1";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_signup);

        // Initializing UI components
        createAcBtn = findViewById(R.id.signup_create_btn);
        loginAcBtn = findViewById(R.id.signup_login_btn);
        usernameText = findViewById(R.id.signup_username_edt);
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

                //makeJsonObjReq();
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
//    private void makeJsonObjReq() {
//        JsonObjectRequest jsonObjReq = new JsonObjectRequest(
//                Request.Method.GET, // HTTP method (GET request)
//                URL_JSON_OBJECT, // API URL
//                null, // Request body (null for GET request)
//                new Response.Listener<JSONObject>() {
//                    @Override
//                    public void onResponse(JSONObject response) {
//                        // Log response for debugging
//                        Log.d("Volley Response", response.toString());
//
//                        // Display response in TextView
//                        msgResponse.setText(response.toString());
//                    }
//                },
//                new Response.ErrorListener() {
//                    @Override
//                    public void onErrorResponse(VolleyError error) {
//                        // Log error details
//                        Log.e("Volley Error", error.toString());
//
//                        // Display an error message in UI
//                        msgResponse.setText("Failed to load data. Please try again.");
//                    }
//                }
//        ) {
//            @Override
//            public Map<String, String> getHeaders() throws AuthFailureError {
//                // Define headers if needed
//                HashMap<String, String> headers = new HashMap<>();
//                // Example headers (uncomment if needed)
//                // headers.put("Authorization", "Bearer YOUR_ACCESS_TOKEN");
//                // headers.put("Content-Type", "application/json");
//                return headers;
//            }
//
//            @Override
//            protected Map<String, String> getParams() {
//                // Define parameters if needed
//                Map<String, String> params = new HashMap<>();
//                // Example parameters (uncomment if needed)
//                // params.put("param1", "value1");
//                // params.put("param2", "value2");
//                return params;
//            }
//        };
//
//        // Adding request to the Volley request queue
//        VolleySingleton.getInstance(getApplicationContext()).addToRequestQueue(jsonObjReq);
//    }
}
