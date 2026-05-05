package com.bigleagues;

import static androidx.test.espresso.Espresso.closeSoftKeyboard;
import static androidx.test.espresso.Espresso.onData;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.hasErrorText;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withHint;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.hamcrest.Matchers.anything;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.bigleagues.auth.LoginActivity;
import com.bigleagues.auth.SignupActivity;
import com.bigleagues.data.SessionManager;
import com.bigleagues.league.ui.CreateLeagueActivity;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class MannySystemTest {

    @Before
    public void clearSavedSession() {
        new SessionManager(ApplicationProvider.getApplicationContext()).clearSession();
    }

    @Test
    public void loginRequiresBothCredentialsBeforeSubmittingRequest() {
        try (ActivityScenario<LoginActivity> scenario = ActivityScenario.launch(LoginActivity.class)) {
            onView(withId(R.id.submitButton)).perform(click());
            onView(withText("Log in")).check(matches(isDisplayed()));
            onView(withId(R.id.usernameEditText)).check(matches(isDisplayed()));
            onView(withId(R.id.passwordEditText)).check(matches(isDisplayed()));

            onView(withId(R.id.usernameEditText)).perform(replaceText("manny_test_user"));
            closeSoftKeyboard();
            onView(withId(R.id.submitButton)).perform(click());
            onView(withText("Log in")).check(matches(isDisplayed()));
            onView(withId(R.id.usernameEditText)).check(matches(withText("manny_test_user")));
            onView(withId(R.id.passwordEditText)).check(matches(withText("")));

            onView(withId(R.id.passwordEditText)).perform(replaceText("test_password"));
            closeSoftKeyboard();
            onView(withId(R.id.usernameEditText)).check(matches(withText("manny_test_user")));
            onView(withId(R.id.passwordEditText)).check(matches(withText("test_password")));
        }
    }

    @Test
    public void signupValidatesStatePasswordAndZipcodeBeforeNetworkCall() {
        try (ActivityScenario<SignupActivity> scenario = ActivityScenario.launch(SignupActivity.class)) {
            onView(withId(R.id.signup_create_btn)).perform(scrollTo(), click());
            onView(withText("Create an Account")).check(matches(isDisplayed()));

            onView(withId(R.id.signup_username_edt)).perform(scrollTo(), replaceText("manny_signup"));
            onView(withId(R.id.signup_email_edt)).perform(scrollTo(), replaceText("manny@example.com"));
            onView(withId(R.id.signup_fname_edt)).perform(scrollTo(), replaceText("Manny"));
            onView(withId(R.id.signup_lname_edt)).perform(scrollTo(), replaceText("Tester"));
            onView(withId(R.id.signup_zipcode_edt)).perform(scrollTo(), replaceText("50014"));
            onView(withId(R.id.signup_state_drop)).perform(scrollTo(), click());
            onData(anything()).atPosition(5).perform(click());
            onView(withId(R.id.signup_password_edt)).perform(scrollTo(), replaceText("password_one"));
            onView(withId(R.id.signup_confirm_edt)).perform(scrollTo(), replaceText("password_two"));
            closeSoftKeyboard();

            onView(withId(R.id.signup_create_btn)).perform(scrollTo(), click());
            onView(withText("Create an Account")).check(matches(isDisplayed()));
            onView(withId(R.id.signup_confirm_edt)).check(matches(withText("password_two")));

            onView(withId(R.id.signup_confirm_edt)).perform(scrollTo(), replaceText("password_one"));
            onView(withId(R.id.signup_zipcode_edt)).perform(scrollTo(), replaceText("123"));
            closeSoftKeyboard();
            onView(withId(R.id.signup_create_btn)).perform(scrollTo(), click());

            onView(withId(R.id.signup_zipcode_edt)).check(matches(withText("123")));
            onView(withText("Create an Account")).check(matches(isDisplayed()));
        }
    }

    @Test
    public void createLeagueValidatesRequiredFieldsZipcodeAndStateInOrder() {
        try (ActivityScenario<CreateLeagueActivity> scenario = ActivityScenario.launch(CreateLeagueActivity.class)) {
            onView(withId(R.id.btn_submit)).perform(click());
            onView(withId(R.id.name_edt)).check(matches(hasErrorText("Enter a league name")));

            onView(withId(R.id.name_edt)).perform(replaceText("Ames Rec League"));
            closeSoftKeyboard();
            onView(withId(R.id.btn_submit)).perform(click());
            onView(withId(R.id.sport_edt)).check(matches(hasErrorText("Enter a sport")));

            onView(withId(R.id.sport_edt)).perform(replaceText("Basketball"));
            onView(withId(R.id.cleague_zipcode_edt)).perform(replaceText("50A14"));
            closeSoftKeyboard();
            onView(withId(R.id.btn_submit)).perform(click());
            onView(withId(R.id.cleague_zipcode_edt)).check(matches(hasErrorText("Enter a 5-digit zipcode")));

            onView(withId(R.id.cleague_zipcode_edt)).perform(replaceText("50014"));
            closeSoftKeyboard();
            onView(withId(R.id.btn_submit)).perform(click());
            onView(withText("Create a new League")).check(matches(isDisplayed()));
            onView(withId(R.id.cleague_zipcode_edt)).check(matches(withText("50014")));
        }
    }

    @Test
    public void homeCreateTeamFlowCarriesLeagueIdAndValidatesTeamForm() {
        try (ActivityScenario<HomeActivity> scenario = ActivityScenario.launch(HomeActivity.class)) {
            onView(withId(R.id.cardCreateTeam)).perform(scrollTo(), click());

            onView(withText("Create Team")).check(matches(isDisplayed()));
            onView(withHint("League ID")).check(matches(isDisplayed()));
            onView(withHint("League ID")).perform(replaceText("42"));
            closeSoftKeyboard();
            onView(withText("Open")).perform(click());

            onView(withText("Create a new Team")).check(matches(isDisplayed()));
            onView(withId(R.id.btn_submit_team)).perform(click());
            onView(withId(R.id.team_name_edt)).check(matches(hasErrorText("Enter a team name")));

            onView(withId(R.id.team_name_edt)).perform(replaceText("Cyclones"));
            closeSoftKeyboard();
            onView(withId(R.id.btn_submit_team)).perform(click());
            onView(withId(R.id.team_sport_edt)).check(matches(hasErrorText("Enter a sport")));
        }
    }
}
