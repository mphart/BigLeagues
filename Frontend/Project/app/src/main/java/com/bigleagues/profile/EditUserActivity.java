package com.bigleagues.profile;

import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.android.volley.Request;
import com.android.volley.toolbox.JsonObjectRequest;
import com.bigleagues.MainActivity;
import com.bigleagues.R;
import com.bigleagues.data.VolleySingleton;

import org.json.JSONObject;
import java.nio.charset.StandardCharsets;

public class EditUserActivity  extends AppCompatActivity {
    private Button deleteAcBtn;
    private static final String URL_DEL = "http://coms-3090-020.class.las.iastate.edu:8080/users/";

    @Override
    protected void onCreate(Bundle savedInstanceState){
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_user);

        deleteAcBtn = findViewById(R.id.edituser_delete_btn);

        deleteAcBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                SharedPreferences prefs = getSharedPreferences("app", MODE_PRIVATE);
                String username = prefs.getString("username", "");
                sendDelUser(username);
            }
        });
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
