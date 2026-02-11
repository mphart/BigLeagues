package com.example.androidexample;

import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import org.w3c.dom.Text;

import java.util.Random;
import java.util.Arrays;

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

    private TextView messageText;     // define message textview variable
    private TextView explanationText;
    private TextView targetText;
    private Button counterButton;     // define counter button variable
    private Random rand = new Random();
    private int[] targets;
    private int maxTargetValue = 10;
    private int minTargetValue = -10;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);             // link to Main activity XML

        /* initialize UI elements */
        messageText = findViewById(R.id.main_msg_txt);      // link to message textview in the Main activity XML
        counterButton = findViewById(R.id.main_counter_btn);// link to counter button in the Main activity XML
        explanationText = findViewById(R.id.expl_text);
        targetText = findViewById(R.id.target_text);

        Log.d("TEST", "after init ui");

        targets = new int[4];
        targets[0] = rand.nextInt(maxTargetValue - minTargetValue + 1) + minTargetValue;
        targets[1] = rand.nextInt(maxTargetValue - minTargetValue + 1) + minTargetValue;
        targets[2] = rand.nextInt(maxTargetValue - minTargetValue + 1) + minTargetValue;
        targets[3] = rand.nextInt(maxTargetValue - minTargetValue + 1) + minTargetValue;

        /* extract data passed into this activity from another activity */
        Bundle extras = getIntent().getExtras();
        if(extras == null) {
            messageText.setText("Mind Number");
        } else {
            boolean playerWon = extras.getBoolean("WON");  // this will come from LoginActivity
            messageText.setText(playerWon ? "Good job!" : "Try again!");
        }
        /* set up important text */
        targetText.setText(Arrays.toString(targets));

        /* click listener on counter button pressed */
        counterButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {

                /* when counter button is pressed, use intent to switch to Counter Activity */
                Intent intent = new Intent(MainActivity.this, CounterActivity.class);
                intent.putExtra("TARGETS", targets);
                startActivity(intent);
            }
        });
    }
}