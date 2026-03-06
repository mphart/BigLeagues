package com.bigleagues;

import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;

import com.bigleagues.auth.LoginActivity;
import com.bigleagues.auth.SignupActivity;
import com.bigleagues.game.GamesActivity;

public class MainActivity extends AppCompatActivity implements View.OnClickListener {

    // Declare button variables
    private Button loginBtn, signupBtn, gamesBtn;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main); // Set the UI layout for the activity

        // Initialize buttons by finding them using their IDs from XML layout
        loginBtn = findViewById(R.id.btnLogin);
        signupBtn = findViewById(R.id.btnSignup);
//        gamesBtn = findViewById(R.id.btnHome); This is a debug button


        /* Set click listeners for each button */
        loginBtn.setOnClickListener(this);
        signupBtn.setOnClickListener(this);
        //gamesBtn.setOnClickListener(this);
    }

    @Override
    public void onClick(View v) {
        int id = v.getId(); // Get the ID of the clicked button

        // Check which button was clicked and start the corresponding activity
        if (id == R.id.btnLogin) {
            startActivity(new Intent(MainActivity.this, LoginActivity.class));
        } else if (id == R.id.btnSignup) {
            startActivity(new Intent(MainActivity.this, SignupActivity.class));
        }
//        else if (id == R.id.btnGames) {
//            startActivity(new Intent(MainActivity.this, HomeActivity.class));
//        }
    }
}
