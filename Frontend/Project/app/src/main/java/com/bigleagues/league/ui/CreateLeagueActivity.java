package com.bigleagues.league.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import com.bigleagues.base.BaseAuthenticatedActivity;

import com.bigleagues.R;
import com.bigleagues.data.SessionManager;
import com.bigleagues.league.LeagueService;
import com.bigleagues.league.model.League;

/**
 * Activity for creating a new sports league.
 * Users can provide the league name, sport, state, and zipcode.
 * The current user becomes the commissioner of the newly created league.
 */
public class CreateLeagueActivity extends BaseAuthenticatedActivity {
    private EditText nameEdt, sportEdt, zipcodeEdt;
    private Spinner stateSpinner;
    private Button submitBtn, cancelBtn;
    private SessionManager sessionManager;

    /** Simple state list for the state selection spinner. */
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

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_league);

        sessionManager = new SessionManager(this);

        nameEdt = findViewById(R.id.name_edt);
        sportEdt = findViewById(R.id.sport_edt);
        zipcodeEdt = findViewById(R.id.cleague_zipcode_edt);
        stateSpinner = findViewById(R.id.cleague_state_drop);
        submitBtn = findViewById(R.id.btn_submit);
        cancelBtn = findViewById(R.id.btn_cancel);

        setupSpinner();

        submitBtn.setOnClickListener(v -> submitLeague());
        cancelBtn.setOnClickListener(v -> finish());
    }

    /**
     * Initializes the state selection spinner with the list of US states.
     */
    private void setupSpinner() {
        ArrayAdapter<String> stateAdapter =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_spinner_item,
                        states
                );
        stateAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        stateSpinner.setAdapter(stateAdapter);
    }

    /**
     * Validates user input and sends a POST request to create the new league.
     * On success, navigates to the {@link LeagueActivity} for the new league.
     */
    private void submitLeague() {
        String name = nameEdt.getText().toString().trim();
        String sport = sportEdt.getText().toString().trim();
        String zipcode = zipcodeEdt.getText().toString().trim();
        String state = stateSpinner.getSelectedItem().toString();

        if (TextUtils.isEmpty(name)) {
            nameEdt.setError("Enter a league name");
            nameEdt.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(sport)) {
            sportEdt.setError("Enter a sport");
            sportEdt.requestFocus();
            return;
        }

        if (!zipcode.matches("\\d{5}")) {
            zipcodeEdt.setError("Enter a 5-digit zipcode");
            zipcodeEdt.requestFocus();
            return;
        }

        if (state.equals("Select a state")) {
            Toast.makeText(this, "Please select a state", Toast.LENGTH_SHORT).show();
            return;
        }

        Long userId = sessionManager.getUserId();

        League l = new League(
                name,
                sport,
                state,
                Integer.parseInt(zipcode),
                userId
        );

        LeagueService service = new LeagueService(this);
        service.createLeague(l, new LeagueService.Callback<Long>() {
            @Override
            public void onSuccess(Long data) {
                Toast.makeText(CreateLeagueActivity.this, "League created!", Toast.LENGTH_SHORT).show();
                Log.d("CREATE", "onSuccess: " + data.toString());
                Intent intent = new Intent(CreateLeagueActivity.this, LeagueActivity.class);
                intent.putExtra("LEAGUE_ID", data);
                startActivity(intent);
            }

            @Override
            public void onError(int statusCode, String message) {
                Toast.makeText(CreateLeagueActivity.this, message, Toast.LENGTH_LONG).show();
                Log.d("CREATE", "onError: " + message);
            }
        });
    }
}
