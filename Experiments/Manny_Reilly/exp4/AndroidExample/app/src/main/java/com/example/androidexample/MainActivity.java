package com.example.androidexample;

import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import org.w3c.dom.Text;

/*

1. To run this project, open the directory "Android Example", otherwise it may not recognize the file structure properly

2. Ensure you are using a compatible version of gradle, to do so you need to check 2 files.

    AndroidExample/Gradle Scripts/build.gradle
    Here, you will have this block of code. Ensure it is set to a compatible version,
    in this case 8.12.2 should be sufficient:
        plugins {
            id 'com.android.application' version '8.12.2' apply false
        }

    Gradle Scripts/gradle-wrapper.properties

3. This file is what actually determines the Gradle version used, 8.13 should be sufficient.
    "distributionUrl=https\://services.gradle.org/distributions/gradle-8.13-bin.zip" ---Edit the version if needed

4. You might be instructed by the plugin manager to upgrade plugins, accept it and you may execute the default selected options.

5. Press "Sync project with gradle files" located at the top right of Android Studio,
   once this is complete you will be able to run the app

   This version is compatible with both JDK 17 and 21. The Java version you want to use can be
   altered in Android Studio->Settings->Build, Execution, Deployment->Build Tools->Gradle

 */


public class MainActivity extends AppCompatActivity {

    private TextView messageText;   // define message textview variable
    private TextView usernameText;  // define username textview variable
    private TextView dataText;
    private Button loginButton;     // define login button variable
    private Button signupButton;    // define signup button variable
    private Button logoutButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);             // link to Main activity XML

        /* initialize UI elements */
        messageText = findViewById(R.id.main_msg_txt);      // link to message textview in the Main activity XML
        usernameText = findViewById(R.id.main_username_txt);// link to username textview in the Main activity XML
        dataText = findViewById(R.id.main_data_txt);
        loginButton = findViewById(R.id.main_login_btn);    // link to login button in the Main activity XML
        signupButton = findViewById(R.id.main_signup_btn);  // link to signup button in the Main activity XML
        logoutButton = findViewById(R.id.main_logout_btn);

        // init shared prefs to stay signed in
        SharedPreferences prefs = getSharedPreferences("app_prefs", MODE_PRIVATE);

        boolean isLogged = false;

        // check to is if logged in
        if (prefs.getBoolean("is_logged", false)){
            messageText.setText("Welcome");
            usernameText.setText(prefs.getString("username", "Log Out and Try Again")); // this will come from LoginActivity
            Log.d("PREFTEST", "Saved is_logged_in=true, username=" + prefs.getString("username", "FAILED"));
            String data = String.format("Your type: %s, Your state: %s, Your birthday: %d/%d/%d.",
                    prefs.getString("user_type", ""),
                    prefs.getString("user_state", ""),
                    prefs.getInt("month", 0),
                    prefs.getInt("day", 0),
                    prefs.getInt("year", 0));
            dataText.setText(data);
            loginButton.setVisibility(View.INVISIBLE);              // set login button invisible
            signupButton.setVisibility(View.INVISIBLE);
            isLogged = true;
            Log.d("PREFTEST","Finished Login");
        }

        /* extract data passed into this activity from another activity */
        Bundle extras = getIntent().getExtras();
        if (!isLogged) {
            if (extras != null) {
                // not logged in, but came here from LoginActivity with extras
                messageText.setText("Welcome");
                usernameText.setText(extras.getString("USERNAME"));

                String data = String.format("Your type: %s, Your state: %s, Your birthday: %d/%d/%d.",
                        extras.getString("USER_TYPE"),
                        extras.getString("STATE"),
                        extras.getInt("MONTH"),
                        extras.getInt("DAY"),
                        extras.getInt("YEAR"));

                dataText.setText(data);
                loginButton.setVisibility(View.INVISIBLE);
                signupButton.setVisibility(View.INVISIBLE);

            } else {
                // not logged in and no extras → default home screen
                messageText.setText("Home Page");
                usernameText.setVisibility(View.INVISIBLE);
                dataText.setVisibility(View.INVISIBLE);
            }
        }

        /* click listener on logout button pressed */
        logoutButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                prefs.edit().clear().apply();

                Intent intent = getPackageManager()
                        .getLaunchIntentForPackage(getPackageName());

                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                startActivity(intent);
                finishAffinity();
            }
        });

        /* click listener on login button pressed */
        loginButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {

                /* when login button is pressed, use intent to switch to Login Activity */
                Intent intent = new Intent(MainActivity.this, LoginActivity.class);
                startActivity(intent);
            }
        });

        /* click listener on signup button pressed */
        signupButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {

                /* when signup button is pressed, use intent to switch to Signup Activity */
                Intent intent = new Intent(MainActivity.this, SignupActivity.class);
                startActivity(intent);
            }
        });
    }
}