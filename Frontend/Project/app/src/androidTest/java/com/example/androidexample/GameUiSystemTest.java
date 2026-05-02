package com.example.androidexample;

import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.filters.LargeTest;

import com.bigleagues.R;
import com.bigleagues.game.ui.CreateGameActivity;
import com.bigleagues.game.ui.GameInfoActivity;

import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import static androidx.core.content.ContextCompat.startActivity;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.typeText;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;

import android.content.Intent;

/**
 * Device/emulator Espresso flows (requires instrumentation).
 * Game package unit tests: {@link SystemTest}.
 */
@RunWith(AndroidJUnit4.class)
@LargeTest
public class GameUiSystemTest {



    @Rule
    public ActivityScenarioRule<CreateGameActivity> createGameRule =
            new ActivityScenarioRule<>(CreateGameActivity.class);

    @Test
    public void createGame() {
        startActivity(new CreateGameActivity().getApplicationContext(), new Intent(), null);
        onView(withId(R.id.team1ID_edt)).perform(typeText("1"));
        onView(withId(R.id.team2ID_edt)).perform(typeText("2"));
        onView(withId(R.id.location_edt)).perform(typeText("State Gym"));
        onView(withId(R.id.date_edt)).perform(typeText("2026-06-01"));
        onView(withId(R.id.time_edt)).perform(typeText("16:30"));
        onView(withId(R.id.btn_submit)).perform(click());

        onView(withText("Team #1 vs Team #2")).check(matches(isDisplayed()));
    }

    @Rule
    public ActivityScenarioRule<GameInfoActivity> viewGameRule =
            new ActivityScenarioRule<>(GameInfoActivity.class);

    @Test
    public void updateGame() {
        onView(withId(R.id.location_edt)).perform(typeText("Lied Rec"));
        onView(withId(R.id.date_edt)).perform(typeText("2026-06-01"));
        onView(withId(R.id.time_edt)).perform(typeText("16:30"));

        onView(withText("Team #1 vs Team #2")).check(matches(isDisplayed()));
    }

    @Test
    public void viewGame() {
        onView(withId(R.id.team1ID_edt)).perform(typeText("1"));
        onView(withId(R.id.team2ID_edt)).perform(typeText("2"));
        onView(withId(R.id.location_edt)).perform(typeText("State Gym"));
        onView(withId(R.id.date_edt)).perform(typeText("2026-06-01"));
        onView(withId(R.id.time_edt)).perform(typeText("16:30"));
        onView(withId(R.id.btn_submit)).perform(click());

        onView(withText("No Matches Found")).check(matches(isDisplayed()));
    }

    @Test
    public void deleteGame() {
        onView(withText("No Matches Found")).check(matches(isDisplayed()));
    }
}
