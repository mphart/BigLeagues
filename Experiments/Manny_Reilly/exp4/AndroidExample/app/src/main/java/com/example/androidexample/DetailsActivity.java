package com.example.androidexample;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.datepicker.CalendarConstraints;
import com.google.android.material.datepicker.DateValidatorPointBackward;
import com.google.android.material.datepicker.MaterialDatePicker;

import java.nio.Buffer;
import java.util.Calendar;
import java.util.TimeZone;

public class DetailsActivity extends AppCompatActivity {
    private Spinner userTypeDrop;
    private Spinner stateDrop;
    private EditText birthDateInput;
    private Button finishAccount;
    private int year;
    private int month;
    private int day;

    @Override
    protected void onCreate(Bundle savedInstanceState){
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_details); //connect to XML

        /* init UI elements */
        userTypeDrop = findViewById(R.id.drop_1);
        stateDrop = findViewById(R.id.drop_2);
        birthDateInput = findViewById(R.id.dateInput);
        finishAccount = findViewById(R.id.finish_details_btn);

        // init shared prefs to stay signed in
        SharedPreferences prefs = getSharedPreferences("app_prefs", MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();

        /* set up the dropdowns*/
        String[] userTypes = {"Select One","Student", "Educator", "Faculty", "Other"};
        String[] states = {
                "Select a state",
                "Alabama", "Alaska", "Arizona", "Arkansas", "California",
                "Colorado", "Connecticut", "Delaware", "Florida", "Georgia",
                "Hawaii", "Idaho", "Illinois", "Indiana", "Iowa",
                "Kansas", "Kentucky", "Louisiana", "Maine", "Maryland",
                "Massachusetts", "Michigan", "Minnesota", "Mississippi", "Missouri",
                "Montana", "Nebraska", "Nevada", "New Hampshire", "New Jersey",
                "New Mexico", "New York", "North Carolina", "North Dakota", "Ohio",
                "Oklahoma", "Oregon", "Pennsylvania", "Rhode Island", "South Carolina",
                "South Dakota", "Tennessee", "Texas", "Utah", "Vermont",
                "Virginia", "Washington", "West Virginia", "Wisconsin", "Wyoming"
        };
        ArrayAdapter<String> userAdapter =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_spinner_item,
                        userTypes
                );
        ArrayAdapter<String> stateAdapter =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_spinner_item,
                        states
                );
        userAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        userTypeDrop.setAdapter(userAdapter);
        stateAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        stateDrop.setAdapter(stateAdapter);

        // check if it is the first auto call on Spinners
        final boolean[] uAutoCall = {true};
        final boolean[] sAutoCall = {true};

        /* gets the users type */
        userTypeDrop.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> adapterView, View view, int i, long l) {
                // avoid first auto selection message
                if(uAutoCall[0]){
                    uAutoCall[0] = false;
                    return;
                }

                String selectedType = userTypes[i];
                Toast.makeText(getApplicationContext(),
                        "You Selected: " + selectedType,
                        Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onNothingSelected(AdapterView<?> adapterView) {
                // nothing need here in this case
            }
        });

        /* gets the users state */
        stateDrop.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> adapterView, View view, int i, long l) {
                // avoid first auto selection message
                if(sAutoCall[0]){
                    sAutoCall[0] = false;
                    return;
                }

                String selectedState = states[i];
                Toast.makeText(getApplicationContext(),
                        "You Selected: " + selectedState,
                        Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onNothingSelected(AdapterView<?> adapterView) {
                // nothing need here in this case
            }
        });

        /* gets the users birth date */
        birthDateInput.setOnClickListener(v -> {

            // make it so you can only select past dates
            long todayUtc = MaterialDatePicker.todayInUtcMilliseconds();
            Calendar startCal = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
            startCal.clear();
            startCal.set(1900, Calendar.JANUARY, 1); // Start: Jan 1, 1900 (in UTC)
            long startMillis = startCal.getTimeInMillis();
            CalendarConstraints constraints = new CalendarConstraints.Builder()
                    .setStart(startMillis)
                    .setEnd(todayUtc)
                    .setValidator(DateValidatorPointBackward.now()) // <= today
                    .build();

            // make the pop-up
            MaterialDatePicker<Long> picker =
                    MaterialDatePicker.Builder.datePicker()
                            .setTitleText("Enter Birth Date")
                            .setCalendarConstraints(constraints)
                            .build();

            // opens calendar in pop-up
            picker.show(getSupportFragmentManager(), "DATE_PICKER");

            // once they have entered the date
            picker.addOnPositiveButtonClickListener(selection -> {
                Calendar calendar = Calendar.getInstance();
                calendar.setTimeInMillis(selection);

                //get date out of the calender
                year = calendar.get(Calendar.YEAR);
                month = calendar.get(Calendar.MONTH) + 1;
                day = calendar.get(Calendar.DAY_OF_MONTH) + 1;

                String formattedDate = month + "/" + day + "/" + year;
                birthDateInput.setText(formattedDate);
            });
        });

        /* saves the users account */
        finishAccount.setOnClickListener(v -> {
            if (userTypeDrop.getSelectedItemPosition() == 0){
                Toast.makeText(getApplicationContext(),
                        "Select a User Type",
                        Toast.LENGTH_SHORT).show();
                return;
            }
            if (stateDrop.getSelectedItemPosition() == 0){
                Toast.makeText(getApplicationContext(),
                        "Select a State",
                        Toast.LENGTH_SHORT).show();
                return;
            }
            if (birthDateInput.getText().toString().trim().isEmpty()){
                Toast.makeText(getApplicationContext(),
                        "Enter your Birth Date",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            // get spinner data
            int userPos = userTypeDrop.getSelectedItemPosition();
            int statePos = stateDrop.getSelectedItemPosition();

            // check if stay signed in and add data
            if(prefs.getBoolean("is_logged", false)){
                editor.putString("user_type", userTypes[userPos]);
                editor.putString("user_state", states[statePos]);
                editor.putInt("year", year);
                editor.putInt("month", month);
                editor.putInt("day", day);
                editor.apply();
            }

            // switch to Main Activity
            Intent intent = new Intent(DetailsActivity.this, MainActivity.class);
            intent.putExtras(getIntent().getExtras());
            intent.putExtra("YEAR", year);
            intent.putExtra("MONTH", month);
            intent.putExtra("DAY", day);
            intent.putExtra("USER_TYPE", userTypes[userPos]);
            intent.putExtra("STATE", states[statePos]);
            startActivity(intent);

        });
    }

}
