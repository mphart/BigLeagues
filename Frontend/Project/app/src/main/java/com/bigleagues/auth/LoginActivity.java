package com.bigleagues.auth;

import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import com.android.volley.AuthFailureError;
import com.android.volley.Request;
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.StringRequest;
import com.bigleagues.HomeActivity;
import com.bigleagues.R;
import com.bigleagues.data.VolleySingleton;

import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

public class LoginActivity extends AppCompatActivity {

    private static final String AUTH_TOKEN_URL = "http://coms-3090-020.class.las.iastate.edu:8080/auth/tok";
    private static final String AUTH_USER_URL = "http://coms-3090-020.class.las.iastate.edu:8080/user";

    private Button submitBtn, forgotPassword;
    private EditText usernameText, passwordText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login); // Set the UI layout

        usernameText = findViewById(R.id.usernameEditText);
        passwordText = findViewById(R.id.passwordEditText);
        submitBtn = findViewById(R.id.submitButton);

        submitBtn.setOnClickListener(new View.OnClickListener(){
            @Override
            public void onClick(View view) {
                submitForm(
                        usernameText.getText().toString(),
                        passwordText.getText().toString()
                );
            }
        });

    }

    protected void submitForm(String usr, String pswd){
        if(!validateFields(usr, pswd)){
            return;
        }

        // Creating a new String request
        StringRequest stringRequest = new StringRequest(
                Request.Method.GET,
                AUTH_TOKEN_URL,
                new Response.Listener<String>() {
                    @Override
                    public void onResponse(String response) {
                        // Log the response for debugging purposes
                        Log.d("Volley Response", response);

                        // store the token in shared prefs
                        SharedPreferences prefs = getSharedPreferences("app", MODE_PRIVATE);
                        SharedPreferences.Editor editor = prefs.edit();
                        editor.putString("token", response);
                        editor.apply();

                        getUserFromToken(response);

                    }
                },
                new Response.ErrorListener() {
                    @Override
                    public void onErrorResponse(VolleyError error) {
                        // Log the error details
                        Log.e("Volley Error", error.toString());

                    }
                }
        ) {
            @Override
            public Map<String, String> getHeaders() {
                // Headers for the request (if needed)
                Map<String, String> headers = new HashMap<>();
                String cred = usr+":"+pswd;
                String basicAuth = "";
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    basicAuth = "Basic " + Base64.getEncoder().encodeToString(cred.getBytes(StandardCharsets.UTF_8));
                }
                 headers.put("Authorization", basicAuth);
//                 headers.put("Content-Type", "application/json");
                return headers;
            }
        };

        // Adding request to the Volley request queue
        VolleySingleton.getInstance(getApplicationContext()).addToRequestQueue(stringRequest);
    }

    protected void getUserFromToken(String token){
        // send request
        JsonObjectRequest req = new JsonObjectRequest(
                Request.Method.GET,
                AUTH_USER_URL,
                null,
                new Response.Listener<JSONObject>(){
                    @Override
                    public void onResponse(JSONObject response) {
                        Log.d("Volley Response", response.toString());
                        SharedPreferences prefs = getSharedPreferences("app", MODE_PRIVATE);
                        SharedPreferences.Editor editor = prefs.edit();
                        editor.putLong("user_id", response.optLong("id", -1L));
                        editor.putString("username", response.optString("username", ""));
                        editor.apply();
                        startActivity(new Intent(LoginActivity.this, HomeActivity.class));
                    }
                },
                new Response.ErrorListener(){
                    @Override
                    public void onErrorResponse(VolleyError error) {
                        Log.e("Volley Error", error.toString());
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
}
