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
 * Activity for editing the details of an existing league.
 * Allows users to modify the league name, sport, state, and zipcode.
 */
public class EditLeagueActivity extends BaseAuthenticatedActivity {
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
        setContentView(R.layout.activity_edit_league);

        sessionManager = new SessionManager(this);

        nameEdt = findViewById(R.id.name_edt);
        sportEdt = findViewById(R.id.sport_edt);
        zipcodeEdt = findViewById(R.id.cleague_zipcode_edt);
        stateSpinner = findViewById(R.id.cleague_state_drop);
        submitBtn = findViewById(R.id.btn_submit);
        cancelBtn = findViewById(R.id.btn_cancel);

        setupSpinner();
        Long leagueId = getIntent().getLongExtra("LEAGUE_ID", -1);

        submitBtn.setOnClickListener(v -> submitLeague(leagueId));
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
     * Validates input fields and sends a PUT request to update the league information.
     * @param id The ID of the league to be updated.
     */
    private void submitLeague(Long id) {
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
        service.putLeague(id, l, new LeagueService.Callback<League>() {

            @Override
            public void onSuccess(League league) {
                Toast.makeText(EditLeagueActivity.this, "League updated!", Toast.LENGTH_SHORT).show();
                Log.d("UPDATE", "Updated league: " + league.name);
                Intent intent = new Intent(EditLeagueActivity.this, LeagueActivity.class);
                intent.putExtra("LEAGUE_ID", league.id);
                startActivity(intent);
            }

            @Override
            public void onError(int statusCode, String message) {
                Toast.makeText(EditLeagueActivity.this, message, Toast.LENGTH_LONG).show();
                Log.e("UPDATE", "Error " + statusCode + ": " + message);
            }
        });
    }
}
