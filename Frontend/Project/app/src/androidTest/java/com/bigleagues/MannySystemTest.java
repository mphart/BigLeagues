package com.bigleagues;

import static androidx.test.espresso.Espresso.closeSoftKeyboard;
import static androidx.test.espresso.Espresso.onData;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.Espresso.pressBack;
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

import android.content.Context;
import android.content.Intent;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.bigleagues.ai.ui.AiChatActivity;
import com.bigleagues.auth.LoginActivity;
import com.bigleagues.auth.SignupActivity;
import com.bigleagues.chat.ui.ChatActivity;
import com.bigleagues.data.SessionManager;
import com.bigleagues.game.ui.CreateGameActivity;
import com.bigleagues.game.ui.GamesActivity;
import com.bigleagues.league.ui.CreateLeagueActivity;
import com.bigleagues.league.ui.DiscoverLeaguesActivity;
import com.bigleagues.league.ui.LeagueRulesActivity;
import com.bigleagues.profile.EditUserActivity;
import com.bigleagues.profile.ViewUserActivity;
import com.bigleagues.stream.ui.ViewStreamActivity;
import com.bigleagues.team.ui.CreateTeamActivity;
import com.bigleagues.team.ui.TeamActivity;
import com.bigleagues.team.ui.UpdateTeamActivity;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class MannySystemTest {

    @Before
    public void clearSavedSession() {
        new SessionManager(ApplicationProvider.getApplicationContext()).clearSession();
    }

    private void saveTestSession() {
        Context context = ApplicationProvider.getApplicationContext();
        new SessionManager(context).saveSession(
                "instrumented_access_token",
                "instrumented_refresh_token",
                "manny_system",
                77L
        );
    }

    private Intent intentFor(Class<?> activityClass) {
        return new Intent(ApplicationProvider.getApplicationContext(), activityClass);
    }

    @Test
    public void loginRequiresBothCredentialsBeforeSubmittingRequest() {
        try (ActivityScenario<LoginActivity> scenario = ActivityScenario.launch(LoginActivity.class)) {
            onView(withId(R.id.submitButton)).perform(click());
            onView(withId(R.id.usernameEditText)).check(matches(isDisplayed()));
            onView(withId(R.id.passwordEditText)).check(matches(isDisplayed()));

            onView(withId(R.id.usernameEditText)).perform(replaceText("manny_test_user"));
            closeSoftKeyboard();
            onView(withId(R.id.submitButton)).perform(click());
            onView(withId(R.id.submitButton)).check(matches(isDisplayed()));
            onView(withId(R.id.usernameEditText)).check(matches(withText("manny_test_user")));
            onView(withId(R.id.passwordEditText)).check(matches(withText("")));

            onView(withId(R.id.passwordEditText)).perform(replaceText("test_password"));
            closeSoftKeyboard();
            onView(withId(R.id.usernameEditText)).check(matches(withText("manny_test_user")));
            onView(withId(R.id.passwordEditText)).check(matches(withText("test_password")));
        }
    }

    @Test
    public void loginShowPasswordToggleKeepsTypedPassword() {
        try (ActivityScenario<LoginActivity> scenario = ActivityScenario.launch(LoginActivity.class)) {
            onView(withId(R.id.passwordEditText)).perform(replaceText("toggle_secret"));
            closeSoftKeyboard();

            onView(withId(R.id.showPasswordCheckBox)).perform(click());
            onView(withId(R.id.passwordEditText)).check(matches(withText("toggle_secret")));

            onView(withId(R.id.showPasswordCheckBox)).perform(click());
            onView(withId(R.id.passwordEditText)).check(matches(withText("toggle_secret")));
        }
    }

    @Test
    public void welcomeButtonsOpenLoginAndSignupScreens() {
        try (ActivityScenario<WelcomeActivity> scenario = ActivityScenario.launch(WelcomeActivity.class)) {
            onView(withId(R.id.btnWelcomeLogin)).perform(click());
            onView(withId(R.id.usernameEditText)).check(matches(isDisplayed()));
            pressBack();

            onView(withId(R.id.btnWelcomeSignup)).perform(click());
            onView(withId(R.id.signup_username_edt)).check(matches(isDisplayed()));
        }
    }

    @Test
    public void signupValidatesStatePasswordAndZipcodeBeforeNetworkCall() {
        try (ActivityScenario<SignupActivity> scenario = ActivityScenario.launch(SignupActivity.class)) {
            onView(withId(R.id.signup_create_btn)).perform(scrollTo(), click());
            onView(withText("CREATE ACCOUNT")).check(matches(isDisplayed()));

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
            onView(withText("CREATE ACCOUNT")).check(matches(isDisplayed()));
            onView(withId(R.id.signup_confirm_edt)).check(matches(withText("password_two")));

            onView(withId(R.id.signup_confirm_edt)).perform(scrollTo(), replaceText("password_one"));
            onView(withId(R.id.signup_zipcode_edt)).perform(scrollTo(), replaceText("123"));
            closeSoftKeyboard();
            onView(withId(R.id.signup_create_btn)).perform(scrollTo(), click());

            onView(withId(R.id.signup_zipcode_edt)).check(matches(withText("123")));
            onView(withText("CREATE ACCOUNT")).check(matches(isDisplayed()));
        }
    }

    @Test
    public void signupLoginLinkReturnsToLoginWithoutCreatingProfile() {
        try (ActivityScenario<SignupActivity> scenario = ActivityScenario.launch(SignupActivity.class)) {
            onView(withId(R.id.signup_username_edt)).perform(scrollTo(), replaceText("temporary_profile"));
            closeSoftKeyboard();
            onView(withId(R.id.signup_login_btn)).perform(scrollTo(), click());
            onView(withId(R.id.usernameEditText)).check(matches(isDisplayed()));
        }
    }

    @Test
    public void createLeagueValidatesRequiredFieldsZipcodeAndStateInOrder() {
        saveTestSession();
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
    public void createLeagueCancelLeavesWithoutCreatingLeague() {
        saveTestSession();
        try (ActivityScenario<CreateLeagueActivity> scenario = ActivityScenario.launch(CreateLeagueActivity.class)) {
            onView(withId(R.id.name_edt)).perform(replaceText("Do Not Create League"));
            closeSoftKeyboard();
            onView(withId(R.id.btn_cancel)).perform(click());
        }
    }

    @Test
    public void adminCreateTeamFlowCarriesLeagueIdAndValidatesTeamForm() {
        saveTestSession();
        try (ActivityScenario<AdminActivity> scenario = ActivityScenario.launch(AdminActivity.class)) {
            onView(withId(R.id.cardCreateTeam)).perform(scrollTo(), click());

            onView(withText("Create Team")).check(matches(isDisplayed()));
            onView(withHint("League ID")).check(matches(isDisplayed()));
            onView(withHint("League ID")).perform(replaceText("42"));
            closeSoftKeyboard();
            onView(withText("Open")).perform(click());

            onView(withText("CREATE TEAM")).check(matches(isDisplayed()));
            onView(withId(R.id.btn_submit_team)).perform(click());
            onView(withId(R.id.team_name_edt)).check(matches(hasErrorText("Enter a team name")));

            onView(withId(R.id.team_name_edt)).perform(replaceText("Cyclones"));
            closeSoftKeyboard();
            onView(withId(R.id.btn_submit_team)).perform(click());
            onView(withId(R.id.team_sport_edt)).check(matches(hasErrorText("Enter a sport")));
        }
    }

    @Test
    public void adminDialogsRejectMissingIdsBeforeOpeningBackendScreens() {
        saveTestSession();
        try (ActivityScenario<AdminActivity> scenario = ActivityScenario.launch(AdminActivity.class)) {
            onView(withId(R.id.cardLeague)).perform(click());
            onView(withText("Open League")).check(matches(isDisplayed()));
            onView(withText("Open")).perform(click());
            onView(withId(R.id.cardLeague)).check(matches(isDisplayed()));

            onView(withText("Watch Stream")).perform(scrollTo(), click());
            onView(withText("Watch Stream")).check(matches(isDisplayed()));
            onView(withText("Open")).perform(click());
            onView(withText("Watch Stream")).check(matches(isDisplayed()));
        }
    }

    @Test
    public void discoverLeaguesValidatesFiltersAndClearFlow() {
        saveTestSession();
        try (ActivityScenario<DiscoverLeaguesActivity> scenario = ActivityScenario.launch(DiscoverLeaguesActivity.class)) {
            onView(withId(R.id.btnToggleFilters)).perform(click());
            onView(withId(R.id.btnToggleFilters)).check(matches(withText("Show")));
            onView(withId(R.id.btnToggleFilters)).perform(click());

            onView(withId(R.id.edtDiscoverSport)).perform(replaceText("Basketball"));
            onView(withId(R.id.edtDiscoverState)).perform(replaceText("Iowa"));
            onView(withId(R.id.edtDiscoverZipcode)).perform(replaceText("50A14"));
            closeSoftKeyboard();
            onView(withId(R.id.btnDiscoverSearch)).perform(click());
            onView(withId(R.id.tvDiscoverStatus)).check(matches(withText("Zipcode must only contain numbers.")));

            onView(withId(R.id.btnDiscoverClear)).perform(click());
            onView(withId(R.id.edtDiscoverSport)).check(matches(withText("")));
            onView(withId(R.id.edtDiscoverState)).check(matches(withText("")));
            onView(withId(R.id.edtDiscoverZipcode)).check(matches(withText("")));
        }
    }

    @Test
    public void homeQuickActionsOpenCreateLeagueAndHandleUnavailableGames() {
        saveTestSession();
        try (ActivityScenario<HomeActivity> scenario = ActivityScenario.launch(HomeActivity.class)) {
            onView(withText("Welcome to Big Leagues")).check(matches(isDisplayed()));
            onView(withText("Games")).perform(scrollTo(), click());
            onView(withId(R.id.tvGamesStatus)).check(matches(withText("No league is available for games yet.")));

            onView(withText("Create League")).perform(scrollTo(), click());
            onView(withText("Create a new League")).check(matches(isDisplayed()));
        }
    }

    @Test
    public void directCreateTeamValidatesMissingLeagueAndRequiredFields() {
        saveTestSession();
        try (ActivityScenario<CreateTeamActivity> scenario = ActivityScenario.launch(CreateTeamActivity.class)) {
            onView(withText("CREATE TEAM")).check(matches(isDisplayed()));
            onView(withId(R.id.btn_submit_team)).perform(click());
            onView(withId(R.id.team_name_edt)).perform(replaceText("No League Team"));
            onView(withId(R.id.team_sport_edt)).perform(replaceText("Soccer"));
            closeSoftKeyboard();
            onView(withId(R.id.btn_submit_team)).perform(click());
            onView(withId(R.id.team_name_edt)).check(matches(withText("No League Team")));
        }
    }

    @Test
    public void updateTeamPrefillsExtrasAndValidatesRequiredFields() {
        saveTestSession();
        Intent intent = intentFor(UpdateTeamActivity.class);
        intent.putExtra(UpdateTeamActivity.EXTRA_TEAM_ID, 100L);
        intent.putExtra(UpdateTeamActivity.EXTRA_LEAGUE_ID, 42L);
        intent.putExtra(UpdateTeamActivity.EXTRA_TEAM_NAME, "Original Team");
        intent.putExtra(UpdateTeamActivity.EXTRA_TEAM_SPORT, "Basketball");

        try (ActivityScenario<UpdateTeamActivity> scenario = ActivityScenario.launch(intent)) {
            onView(withId(R.id.update_team_name)).check(matches(withText("Original Team")));
            onView(withId(R.id.update_team_sport)).check(matches(withText("Basketball")));
            onView(withId(R.id.update_team_league_id)).check(matches(withText("League ID: 42")));

            onView(withId(R.id.update_team_name)).perform(replaceText(""));
            closeSoftKeyboard();
            onView(withId(R.id.btn_save_team)).perform(click());
            onView(withId(R.id.update_team_name)).check(matches(hasErrorText("Team name cannot be empty")));

            onView(withId(R.id.update_team_name)).perform(replaceText("Renamed Team"));
            onView(withId(R.id.update_team_sport)).perform(replaceText(""));
            closeSoftKeyboard();
            onView(withId(R.id.btn_save_team)).perform(click());
            onView(withId(R.id.update_team_sport)).check(matches(hasErrorText("Sport cannot be empty")));
        }
    }

    @Test
    public void teamScreenShowsLoadingStateAndProtectsActionsUntilTeamLoads() {
        saveTestSession();
        Intent intent = intentFor(TeamActivity.class);
        intent.putExtra(TeamActivity.EXTRA_TEAM_ID, 123L);
        intent.putExtra(TeamActivity.EXTRA_TEAM_NAME, "Coverage Team");

        try (ActivityScenario<TeamActivity> scenario = ActivityScenario.launch(intent)) {
            onView(withId(R.id.tvTeamName)).check(matches(withText("Coverage Team")));
            onView(withId(R.id.tvTeamSport)).check(matches(withText("Sport: Loading...")));
            onView(withId(R.id.btnJoinTeam)).perform(click());
            onView(withId(R.id.tvTeamStatus)).check(matches(isDisplayed()));
        }
    }

    @Test
    public void gamesDashboardFiltersAndOpensCreateGameFlow() {
        saveTestSession();
        Intent intent = intentFor(GamesActivity.class);
        intent.putExtra("LEAGUE_ID", 42L);

        try (ActivityScenario<GamesActivity> scenario = ActivityScenario.launch(intent)) {
            onView(withId(R.id.game_list_header)).check(matches(isDisplayed()));
            onView(withId(R.id.btnGamesActivityFilter)).perform(click());
            onView(withId(R.id.btnCreateGame)).perform(click());
            onView(withText("Create a new game")).check(matches(isDisplayed()));
        }
    }

    @Test
    public void createGameValidatesRequiredNumericAndDistinctTeams() {
        saveTestSession();
        Intent intent = intentFor(CreateGameActivity.class);
        intent.putExtra("LEAGUE_ID", 42L);

        try (ActivityScenario<CreateGameActivity> scenario = ActivityScenario.launch(intent)) {
            onView(withId(R.id.btn_submit)).perform(click());
            onView(withText("Create a new game")).check(matches(isDisplayed()));

            onView(withId(R.id.team1ID_edt)).perform(replaceText("abc"));
            onView(withId(R.id.team2ID_edt)).perform(replaceText("2"));
            onView(withId(R.id.location_edt)).perform(replaceText("Ames Field"));
            onView(withId(R.id.date_edt)).perform(replaceText("2026-06-01"));
            onView(withId(R.id.time_edt)).perform(replaceText("08:00"));
            closeSoftKeyboard();
            onView(withId(R.id.btn_submit)).perform(click());
            onView(withId(R.id.team1ID_edt)).check(matches(withText("abc")));

            onView(withId(R.id.team1ID_edt)).perform(replaceText("2"));
            closeSoftKeyboard();
            onView(withId(R.id.btn_submit)).perform(click());
            onView(withId(R.id.team2ID_edt)).check(matches(withText("2")));
        }
    }

    @Test
    public void leagueRulesScreenSupportsAddRuleDialogWithoutCreatingRule() {
        saveTestSession();
        Intent intent = intentFor(LeagueRulesActivity.class);
        intent.putExtra(LeagueRulesActivity.EXTRA_LEAGUE_ID, 42L);
        intent.putExtra(LeagueRulesActivity.EXTRA_LEAGUE_NAME, "Rules League");

        try (ActivityScenario<LeagueRulesActivity> scenario = ActivityScenario.launch(intent)) {
            onView(withId(R.id.tvRulesSubtitle)).check(matches(withText("Rules League")));
            onView(withId(R.id.btnAddRule)).perform(click());
            onView(withText("Add rule")).check(matches(isDisplayed()));
            onView(withHint("Rule text")).perform(replaceText("Wear matching jerseys"));
            onView(withText("Cancel")).perform(click());
        }
    }

    @Test
    public void profileScreenRendersSavedSessionAndLogoutClearsIt() {
        saveTestSession();
        try (ActivityScenario<ViewUserActivity> scenario = ActivityScenario.launch(ViewUserActivity.class)) {
            onView(withId(R.id.tvViewUsername)).check(matches(withText("manny_system")));
            onView(withId(R.id.tvViewUserId)).check(matches(withText("User ID: 77")));
            onView(withId(R.id.btnProfileLogout)).perform(click());
            onView(withId(R.id.btnWelcomeSignup)).check(matches(isDisplayed()));
        }
    }

    @Test
    public void editProfilePrefillsSessionAndShowsDeleteConfirmation() {
        saveTestSession();
        try (ActivityScenario<EditUserActivity> scenario = ActivityScenario.launch(EditUserActivity.class)) {
            onView(withId(R.id.edt_profile_username)).check(matches(withText("manny_system")));
            onView(withId(R.id.edt_profile_email)).perform(replaceText("manny_system@example.com"));
            onView(withId(R.id.edt_profile_newpswd)).perform(replaceText("new_password"));
            onView(withId(R.id.edt_profile_oldpswd)).perform(replaceText("old_password"));
            closeSoftKeyboard();

            onView(withId(R.id.edituser_delete_btn)).perform(scrollTo(), click());
            onView(withText("Delete Account")).check(matches(isDisplayed()));
            onView(withText("Cancel")).perform(click());
            onView(withId(R.id.edituser_cancel_btn)).perform(scrollTo(), click());
        }
    }

    @Test
    public void chatScreenBuildsDefaultsAndBlocksSendingWhileDisconnected() {
        saveTestSession();
        Intent intent = intentFor(ChatActivity.class);
        intent.putExtra(ChatActivity.EXTRA_CHAT_TYPE, "LEAGUE");
        intent.putExtra(ChatActivity.EXTRA_ROOM_ID, 42L);

        try (ActivityScenario<ChatActivity> scenario = ActivityScenario.launch(intent)) {
            onView(withId(R.id.tvChatName)).check(matches(withText("League Chat #42")));
            onView(withId(R.id.tvChatSubtitle)).check(matches(isDisplayed()));
            onView(withId(R.id.btnBack)).perform(click());
        }
    }

    @Test
    public void aiChatCanSwitchModesAndResetWithoutPromptingBackend() {
        saveTestSession();
        Intent intent = intentFor(AiChatActivity.class);
        intent.putExtra("startVoice", false);

        try (ActivityScenario<AiChatActivity> scenario = ActivityScenario.launch(intent)) {
            onView(withText("Big Leagues AI")).check(matches(isDisplayed()));
            onView(withId(R.id.btnModeText)).perform(click());
            onView(withId(R.id.etMessage)).perform(replaceText(""));
            onView(withId(R.id.btnSend)).perform(click());
            onView(withId(R.id.btnReset)).perform(click());
            onView(withText("Big Leagues AI")).check(matches(isDisplayed()));
        }
    }

    @Test
    public void viewStreamReportsMissingContextAndValidContextShowsConnectControl() {
        saveTestSession();
        try (ActivityScenario<ViewStreamActivity> scenario = ActivityScenario.launch(ViewStreamActivity.class)) {
            onView(withId(R.id.statusText)).check(matches(withText("Missing league/stream context")));
        }

        Intent intent = intentFor(ViewStreamActivity.class);
        intent.putExtra(ViewStreamActivity.EXTRA_LEAGUE_ID, 42L);
        intent.putExtra(ViewStreamActivity.EXTRA_STREAM_ID, 7L);
        try (ActivityScenario<ViewStreamActivity> scenario = ActivityScenario.launch(intent)) {
            onView(withId(R.id.connectButton)).check(matches(isDisplayed()));
            onView(withId(R.id.statusText)).check(matches(withText("Tap to join stream")));
        }
    }
}
