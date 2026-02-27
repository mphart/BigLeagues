package com.example.androidexample;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.android.volley.Request;
import com.android.volley.toolbox.StringRequest;

public class EditUserActivity  extends AppCompatActivity {
    private Button deleteAcBtn;
    private static final String URL_DEL = "http://coms-3090-020.class.las.iastate.edu:8080/users";

    @Override
    protected void onCreate(Bundle savedInstanceState){
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_user);

        deleteAcBtn = findViewById(R.id.edituser_delete_btn);

        deleteAcBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int id = 1; // temporary till we add a saved account
                sendDelUser(id);
            }
        });
    }

    private void sendDelUser(int userId){
        String url = URL_DEL + userId;
        // If real backend, replace with your real URL

        StringRequest request = new StringRequest(
                Request.Method.DELETE,
                url,
                response -> {
                    Log.d("DELETE_SUCCESS", "Response: " + response);
                    Toast.makeText(this, "User deleted!", Toast.LENGTH_SHORT).show();
                },

                error -> {
                    Log.e("DELETE_ERROR", error.toString());

                    if (error.networkResponse != null) {
                        Log.e("DELETE_ERROR", "Status: " + error.networkResponse.statusCode);

                        if (error.networkResponse.data != null) {
                            String body = new String(error.networkResponse.data);
                            Log.e("DELETE_ERROR", "Body: " + body);
                        }
                    }
                }
        );

        VolleySingleton.getInstance(getApplicationContext()).addToRequestQueue(request);
    }
}
