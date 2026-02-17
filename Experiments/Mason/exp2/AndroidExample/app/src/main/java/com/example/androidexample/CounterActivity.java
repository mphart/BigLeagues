package com.example.androidexample;

import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

public class CounterActivity extends AppCompatActivity {

    private TextView numberTxt; // define number textview variable
    private Button increaseBtn; // define increase button variable
    private Button decreaseBtn; // define decrease button variable
    private Button backBtn;     // define back button variable

    private int counter = 0;    // counter variable
    private int[] targets;
    private int currIndex = 0;
    private boolean playerWins = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_counter);

        /* initialize UI elements */
        numberTxt = findViewById(R.id.number);
        increaseBtn = findViewById(R.id.counter_increase_btn);
        decreaseBtn = findViewById(R.id.counter_decrease_btn);
        backBtn = findViewById(R.id.counter_back_btn);

        increaseBtn.setText("+5");
        decreaseBtn.setText("-1");
        backBtn.setText("Confirm");

        Bundle extras = getIntent().getExtras();
        if(extras != null){
            targets = extras.getIntArray("TARGETS");
        }


        /* when increase btn is pressed, counter++, reset number textview */
        increaseBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                numberTxt.setText(String.valueOf(counter + 5));
                counter += 5;
            }
        });

        /* when decrease btn is pressed, counter--, reset number textview */
        decreaseBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                numberTxt.setText(String.valueOf(--counter));
            }
        });

        /* when back btn is pressed, switch back to MainActivity */
        backBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if(currIndex < targets.length){
                    if(Integer.parseInt((String) numberTxt.getText()) != targets[currIndex]){
                        playerWins = false;
                        currIndex = targets.length;
                        exitToMain();
                    } else {

                        currIndex++;
                    }
                } else {
                    exitToMain();
                }
                counter = 0;
                numberTxt.setText(String.valueOf(counter));
            }
        });

    }

    protected void exitToMain(){
        Intent intent = new Intent(CounterActivity.this, MainActivity.class);
        intent.putExtra("WON", playerWins);  // key-value to pass to the MainActivity
        startActivity(intent);
    }
}