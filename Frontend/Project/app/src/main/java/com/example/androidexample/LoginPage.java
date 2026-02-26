package com.example.androidexample;

import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.graphics.Color;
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

import org.json.JSONException;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

public class LoginPage extends AppCompatActivity {

    private static final String AUTH_LOGIN_URL = "http://10.0.2.2:3000/auth/login";


    private Button submitBtn, forgotPassword;
    private EditText usernameText, passwordText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.login_page); // Set the UI layout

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

        JSONObject body = new JSONObject();
        try{
            body.put("identity", usr);
            body.put("password", pswd);
        } catch(JSONException e){
            Log.e("JSON Error", "An error occurred when setting up the JSON object for request body");
            return;
        }

        // send request
        JsonObjectRequest req = new JsonObjectRequest(
               Request.Method.GET,
               AUTH_LOGIN_URL,
               body,
                new Response.Listener<JSONObject>(){
                    @Override
                    public void onResponse(JSONObject response) {
                        Log.d("Volley Response", response.toString());
                        startActivity(new Intent(LoginPage.this, MainActivity.class));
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
                // headers.put("Authorization", "Bearer YOUR_ACCESS_TOKEN");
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
