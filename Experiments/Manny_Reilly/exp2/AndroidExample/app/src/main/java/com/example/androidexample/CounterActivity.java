package com.example.androidexample;

import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.ImageButton;

public class CounterActivity extends AppCompatActivity {

    private TextView numberTxt; // define number textview variable
    private ImageButton ballBtn; // define increase button variable
    private Button upgradeBtn; // define decrease button variable
    private Button backBtn;     // define back button variable
    private int counter;    // counter variable
    private int level = 1;      // level determines multipler and cost to upgrade
    private static final int difficulty = 25; // how hard it is to level up.


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_counter);

        /* initialize UI elements */
        numberTxt = findViewById(R.id.number);
        ballBtn = findViewById(R.id.counter_increase_btn);
        upgradeBtn = findViewById(R.id.counter_decrease_btn);
        backBtn = findViewById(R.id.counter_back_btn);

        /* get previous score if available */
        Bundle extras = getIntent().getExtras();
        if(extras == null) {
            counter = 0;
            level = 1;
        } else {
            counter = extras.getInt("S");
            level = extras.getInt("L");
        }

        // update text with score
        numberTxt.setText(String.valueOf(counter));
        checkUpgrade();


        /* when increase btn is pressed, counter++, reset number textview */
        ballBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                counter += level;
                numberTxt.setText(String.valueOf(counter));
                checkUpgrade();
            }
        });

        /* when decrease btn is pressed, counter--, reset number textview */
        upgradeBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                counter -= (int) (difficulty * Math.pow(level, 2));
                level++;
                numberTxt.setText(String.valueOf(counter));
                checkUpgrade();
            }
        });

        /* when back btn is pressed, switch back to MainActivity */
        backBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(CounterActivity.this, MainActivity.class);
                intent.putExtra("S", counter);  // key-value to pass the score
                intent.putExtra("L", level);
                startActivity(intent);
            }
        });

    }
    private void checkUpgrade(){
        if(counter >= difficulty * Math.pow(level, 2)){
            upgradeBtn.setVisibility(View.VISIBLE);
            upgradeBtn.setClickable(true);
            upgradeBtn.setText(String.format("Upgrade cost: %s", difficulty * Math.pow(level, 2)));
        } else {
            upgradeBtn.setVisibility(View.INVISIBLE);
            upgradeBtn.setClickable(false);
        }
    }
}