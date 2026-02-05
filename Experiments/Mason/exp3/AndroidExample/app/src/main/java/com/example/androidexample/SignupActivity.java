package com.example.androidexample;

import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

public class SignupActivity extends AppCompatActivity {

    private EditText emailEditText;
    private EditText usernameEditText;  // define username edittext variable
    private EditText passwordEditText;  // define password edittext variable
    private EditText confirmEditText;   // define confirm edittext variable
    private Button loginButton;         // define login button variable
    private Button signupButton;        // define signup button variable
    private RatingBar ratingBar;
    private TextView ratingText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_signup);

        /* initialize UI elements */
        emailEditText = findViewById(R.id.signup_email_edt);
        usernameEditText = findViewById(R.id.signup_username_edt);  // link to username edtext in the Signup activity XML
        passwordEditText = findViewById(R.id.signup_password_edt);  // link to password edtext in the Signup activity XML
        confirmEditText = findViewById(R.id.signup_confirm_edt);    // link to confirm edtext in the Signup activity XML
        loginButton = findViewById(R.id.signup_login_btn);    // link to login button in the Signup activity XML
        signupButton = findViewById(R.id.signup_signup_btn);  // link to signup button in the Signup activity XML
        ratingBar = findViewById(R.id.pswd_rating_bar);
        ratingBar.setVisibility(View.INVISIBLE);
        ratingText = findViewById(R.id.pswd_rating_text);
        ratingBar.setVisibility(View.INVISIBLE);

        passwordEditText.addTextChangedListener(new TextWatcher(){
            @Override
            public void beforeTextChanged(CharSequence charSequence, int i, int i1, int i2) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int count, int after){
            }
            @Override
            public void afterTextChanged(Editable editable) {
                int pStrength = passwordStrength(passwordEditText.getText().toString());
                ratingBar.setRating(pStrength);
                ratingBar.setVisibility(View.VISIBLE);
                ratingText.setText(String.format("Password strength: %d", pStrength));
                ratingText.setVisibility(View.VISIBLE);
            }
        });

        /* click listener on login button pressed */
        loginButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {

                /* when login button is pressed, use intent to switch to Login Activity */
                Intent intent = new Intent(SignupActivity.this, LoginActivity.class);
                startActivity(intent);  // go to LoginActivity
            }
        });

        /* click listener on signup button pressed */
        signupButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {

                /* grab strings from user inputs */
                String username = usernameEditText.getText().toString();
                String password = passwordEditText.getText().toString();
                String confirm = confirmEditText.getText().toString();
                String email = emailEditText.getText().toString();

                if (validateInput(email, username, password, confirm)){
                    Toast.makeText(getApplicationContext(), "Signing up", Toast.LENGTH_LONG).show();
                    Intent intent = new Intent(SignupActivity.this, MainActivity.class);
                    intent.putExtra("USERNAME", username);
                    intent.putExtra("PASSWORD", password);
                    intent.putExtra("EMAIL", email);
                    startActivity(intent);
                }
            }
        });
    }

    public boolean validateInput(String email, String username, String password, String confirm){
        if(email.length() == 0 || username.length() == 0 || password.length() == 0 || confirm.length() == 0){
            Toast.makeText(getApplicationContext(), "Please fill all fields", Toast.LENGTH_LONG).show();
            return false;
        }
        if(!password.equals(confirm)){
            Toast.makeText(getApplicationContext(), "Password don't match", Toast.LENGTH_LONG).show();
            return false;
        }
        String[] emailSplit = email.split("@");
        if(emailSplit.length != 2){
            Toast.makeText(getApplicationContext(), "Invalid email", Toast.LENGTH_LONG).show();
            return false;
        }
        if(password.length() < 5){
            Toast.makeText(getApplicationContext(), "Password must be at least 5 characters", Toast.LENGTH_LONG).show();
            return false;
        }
        return true;
    }

    public int passwordStrength(String password){

        int str = 0;
        if(password.length() >= 8){
            str+=1;
        }
        if(password.contains("!") || password.contains("@") || password.contains("#") || password.contains("$")){
            str++;
        }
        if(password.matches(".*[A-Z].*")){
            str++;
        }
        if(password.matches(".*[a-z].*")){
            str++;
        }
        if(password.contains("%") || password.contains("^") || password.contains("&") || password.contains("&")){
            str++;
        }

        return str;
    }
}