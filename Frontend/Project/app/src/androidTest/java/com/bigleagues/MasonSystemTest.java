package com.bigleagues;

import static androidx.test.espresso.Espresso.closeSoftKeyboard;
import static androidx.test.espresso.Espresso.onData;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.hamcrest.Matchers.anything;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.filters.LargeTest;

import com.android.volley.NetworkResponse;
import com.android.volley.VolleyError;
import com.bigleagues.auth.LoginActivity;
import com.bigleagues.auth.SignupActivity;
import com.bigleagues.bet.BettingService;
import com.bigleagues.bet.ui.PlaceBetActivity;
import com.bigleagues.bet.model.Bet;
import com.bigleagues.bet.model.BettingLine;
import com.bigleagues.data.PermissionBits;
import com.bigleagues.data.SessionManager;
import com.bigleagues.game.model.Game;
import com.bigleagues.game.model.GameStat;
import com.bigleagues.game.model.GameStatType;
import com.bigleagues.game.model.GameStatus;
import com.bigleagues.game.model.GameStream;
import com.bigleagues.game.ui.CreateGameActivity;
import com.bigleagues.profile.EditUserActivity;
import com.bigleagues.stream.ui.HostStreamActivity;
import com.bigleagues.stream.ui.ViewStreamActivity;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.webrtc.IceCandidate;
import org.webrtc.SessionDescription;

import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RunWith(AndroidJUnit4.class)
@LargeTest
public class MasonSystemTest {

    private static class TestService extends Service {
        TestService() {
            super(ApplicationProvider.getApplicationContext());
        }

        String callParseError(VolleyError error) {
            return parseError(error);
        }

        Map<String, String> callAuthHeaders() throws Exception {
            return authHeaders();
        }
    }

    @Before
    public void clearSavedSession() {
        new SessionManager(ApplicationProvider.getApplicationContext()).clearSession();
    }

    @Test
    public void auth_login_requiresFields_and_preservesTypedInput() {
        try (ActivityScenario<LoginActivity> scenario = ActivityScenario.launch(LoginActivity.class)) {
            onView(withId(R.id.usernameEditText)).perform(replaceText("coverage_user"));
            onView(withId(R.id.submitButton)).perform(click());
            onView(withId(R.id.usernameEditText)).check(matches(withText("coverage_user")));
            onView(withId(R.id.passwordEditText)).check(matches(withText("")));
        }
    }

    @Test
    public void auth_signup_rejectsInvalidFormThenRetainsValues() {
        try (ActivityScenario<SignupActivity> scenario = ActivityScenario.launch(SignupActivity.class)) {
            onView(withId(R.id.signup_username_edt)).perform(scrollTo(), replaceText("new_user"));
            onView(withId(R.id.signup_email_edt)).perform(scrollTo(), replaceText("new@user.com"));
            onView(withId(R.id.signup_fname_edt)).perform(scrollTo(), replaceText("New"));
            onView(withId(R.id.signup_lname_edt)).perform(scrollTo(), replaceText("User"));
            onView(withId(R.id.signup_zipcode_edt)).perform(scrollTo(), replaceText("5001"));
            onView(withId(R.id.signup_state_drop)).perform(scrollTo(), click());
            onData(anything()).atPosition(10).perform(click());
            onView(withId(R.id.signup_password_edt)).perform(scrollTo(), replaceText("pw1"));
            onView(withId(R.id.signup_confirm_edt)).perform(scrollTo(), replaceText("pw2"));
            closeSoftKeyboard();
            onView(withId(R.id.signup_create_btn)).perform(scrollTo(), click());

            onView(withId(R.id.signup_username_edt)).check(matches(withText("new_user")));
            onView(withId(R.id.signup_zipcode_edt)).check(matches(withText("5001")));
            onView(withText("Create an Account")).check(matches(isDisplayed()));
        }
    }

    @Test
    public void game_createGame_rejectsSameTeamIds() {
        try (ActivityScenario<CreateGameActivity> scenario = ActivityScenario.launch(CreateGameActivity.class)) {
            onView(withId(R.id.team1ID_edt)).perform(replaceText("2"));
            onView(withId(R.id.team2ID_edt)).perform(replaceText("2"));
            onView(withId(R.id.location_edt)).perform(replaceText("Rec Center"));
            onView(withId(R.id.date_edt)).perform(replaceText("2026-06-01"));
            onView(withId(R.id.time_edt)).perform(replaceText("17:30"));
            closeSoftKeyboard();
            onView(withId(R.id.btn_submit)).perform(click());

            onView(withId(R.id.team1ID_edt)).check(matches(withText("2")));
            onView(withId(R.id.team2ID_edt)).check(matches(withText("2")));
        }
    }

    @Test
    public void bet_modelConstructorAndGetters_areMapped() {
        Bet bet = new Bet(11L, "points", 99L, 25, "PENDING", 5L, 8L, 13L);
        assertEquals(11L, bet.getBetId());
        assertEquals("points", bet.getStatName());
        assertEquals(99L, bet.getStatId());
        assertEquals(25, bet.getAmount());
        assertEquals("PENDING", bet.getStatus());
        assertEquals(5L, bet.getGameId());
        assertEquals(8L, bet.getTeamId());
        assertEquals(13L, bet.getPlayerId());
    }

    @Test
    public void bet_bettingLine_isDefensiveCopyAndUnmodifiable() {
        Map<String, Double> source = new HashMap<>();
        source.put("42_points", 18.5);
        BettingLine line = new BettingLine(9L, -3.5, -110, 120, source);

        source.put("42_points", 22.5);
        assertEquals(Double.valueOf(18.5), line.getPlayerStatLines().get("42_points"));

        boolean threw = false;
        try {
            line.getPlayerStatLines().put("x", 1.0);
        } catch (UnsupportedOperationException ex) {
            threw = true;
        }
        assertTrue(threw);
    }

    @Test
    public void bettingService_parseWalletBalance_supportsKnownKeys() throws Exception {
        Method parseWallet = BettingService.class.getDeclaredMethod("parseWalletBalance", JSONObject.class);
        parseWallet.setAccessible(true);

        JSONObject balance = new JSONObject().put("balance", 41.0);
        JSONObject walletBalance = new JSONObject().put("walletBalance", 42.0);
        JSONObject amount = new JSONObject().put("amount", 43.0);
        JSONObject unknown = new JSONObject().put("other", 1.0);

        assertEquals(41.0, (Double) parseWallet.invoke(null, balance), 0.0001);
        assertEquals(42.0, (Double) parseWallet.invoke(null, walletBalance), 0.0001);
        assertEquals(43.0, (Double) parseWallet.invoke(null, amount), 0.0001);
        assertNull(parseWallet.invoke(null, unknown));
    }

    @Test
    @SuppressWarnings("unchecked")
    public void bettingService_parseRequiredStatsArray_trimsAndDeduplicates() throws Exception {
        Method parseArray = BettingService.class.getDeclaredMethod("parseRequiredStatsArray", JSONArray.class);
        parseArray.setAccessible(true);

        JSONArray input = new JSONArray();
        input.put(" points ");
        input.put("assists");
        input.put("points");
        input.put("");

        List<String> out = (List<String>) parseArray.invoke(null, input);
        assertEquals(2, out.size());
        assertEquals("points", out.get(0));
        assertEquals("assists", out.get(1));
    }

    @Test
    @SuppressWarnings("unchecked")
    public void bettingService_parseRequiredStatsObject_supportsMultipleFieldNames() throws Exception {
        Method parseObj = BettingService.class.getDeclaredMethod("parseRequiredStatsObject", JSONObject.class);
        parseObj.setAccessible(true);

        JSONObject payload = new JSONObject();
        payload.put("required_stats", new JSONArray().put("team1Score").put("team2Score"));

        List<String> out = (List<String>) parseObj.invoke(null, payload);
        assertEquals(2, out.size());
        assertEquals("team1Score", out.get(0));
        assertEquals("team2Score", out.get(1));
    }

    @Test
    public void bettingService_parseBettingLine_mapsCoreValues() throws Exception {
        Method parseBettingLine = BettingService.class.getDeclaredMethod("parseBettingLine", JSONObject.class);
        parseBettingLine.setAccessible(true);

        JSONObject payload = new JSONObject();
        payload.put("gameId", 100L);
        payload.put("team1Spread", -2.5);
        payload.put("team1MoneyLine", -125);
        payload.put("team2MoneyLine", 115);
        payload.put("playerStatLines", new JSONObject().put("55_points", 20.5));

        BettingLine line = (BettingLine) parseBettingLine.invoke(null, payload);
        assertEquals(100L, line.getGameId());
        assertEquals(Double.valueOf(-2.5), line.getTeam1Spread());
        assertEquals(Integer.valueOf(-125), line.getTeam1MoneyLine());
        assertEquals(Integer.valueOf(115), line.getTeam2MoneyLine());
        assertEquals(Double.valueOf(20.5), line.getPlayerStatLines().get("55_points"));
    }

    @Test
    public void placeBetActivity_parseStatNameFromKey_extractsSuffix() throws Exception {
        Method parseStatNameFromKey = PlaceBetActivity.class.getDeclaredMethod("parseStatNameFromKey", String.class);
        parseStatNameFromKey.setAccessible(true);

        assertEquals("points", parseStatNameFromKey.invoke(null, "42_points"));
        assertEquals("assists", parseStatNameFromKey.invoke(null, "7_assists"));
        assertEquals("", parseStatNameFromKey.invoke(null, "42"));
        assertEquals("", parseStatNameFromKey.invoke(null, "bad_"));
        assertEquals("", parseStatNameFromKey.invoke(null, ""));
    }

    @Test
    public void service_parseError_prefersBodyMessageThenFallbacks() {
        TestService service = new TestService();
        NetworkResponse withBody = new NetworkResponse(
                400,
                "server says no".getBytes(StandardCharsets.UTF_8),
                Collections.emptyMap(),
                false
        );
        VolleyError bodyError = new VolleyError(withBody);
        assertEquals("server says no", service.callParseError(bodyError));

        VolleyError messageOnly = new VolleyError("plain-message");
        assertEquals("plain-message", service.callParseError(messageOnly));

        VolleyError empty = new VolleyError((String) null);
        assertEquals("Unknown error", service.callParseError(empty));
    }

    @Test
    public void service_authHeaders_requiresToken_and_setsBearerAndContentType() throws Exception {
        SessionManager session = new SessionManager(ApplicationProvider.getApplicationContext());
        session.clearSession();

        TestService service = new TestService();
        try {
            service.callAuthHeaders();
            fail("Expected missing-token authHeaders to throw");
        } catch (Exception expected) {
            assertTrue(expected.getMessage().contains("Missing token"));
        }

        session.saveSession("access-token", null, "user", 1L);
        Map<String, String> headers = service.callAuthHeaders();
        assertEquals("Bearer access-token", headers.get("Authorization"));
        assertEquals("application/json", headers.get("Content-Type"));
    }

    @Test
    public void auth_login_shouldClearSession_reflects401And403() throws Exception {
        try (ActivityScenario<LoginActivity> scenario = ActivityScenario.launch(LoginActivity.class)) {
            scenario.onActivity(activity -> {
                try {
                    Method shouldClear = LoginActivity.class.getDeclaredMethod("shouldClearSession", VolleyError.class);
                    shouldClear.setAccessible(true);

                    VolleyError err401 = new VolleyError(new NetworkResponse(401, new byte[0], Collections.emptyMap(), false));
                    VolleyError err403 = new VolleyError(new NetworkResponse(403, new byte[0], Collections.emptyMap(), false));
                    VolleyError err500 = new VolleyError(new NetworkResponse(500, new byte[0], Collections.emptyMap(), false));

                    assertTrue((boolean) shouldClear.invoke(activity, err401));
                    assertTrue((boolean) shouldClear.invoke(activity, err403));
                    assertFalse((boolean) shouldClear.invoke(activity, err500));
                    assertFalse((boolean) shouldClear.invoke(activity, new Object[]{null}));
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            });
        }
    }

    @Test
    public void profile_formatBalance_formatsCurrency() throws Exception {
        Method formatBalance = EditUserActivity.class.getDeclaredMethod("formatBalance", double.class);
        formatBalance.setAccessible(true);

        assertEquals("$0.00", (String) formatBalance.invoke(null, 0.0));
        assertEquals("$12.30", (String) formatBalance.invoke(null, 12.3));
        assertEquals("$999.99", (String) formatBalance.invoke(null, 999.99));
    }

    @Test
    public void stream_host_sdpAndIceSerialization_containsExpectedFields() throws Exception {
        HostStreamActivity host = new HostStreamActivity();

        Method sdpToJson = HostStreamActivity.class.getDeclaredMethod("sdpToJson", SessionDescription.class);
        sdpToJson.setAccessible(true);
        JSONObject sdpJson = (JSONObject) sdpToJson.invoke(
                host,
                new SessionDescription(SessionDescription.Type.OFFER, "v=0")
        );
        assertEquals("offer", sdpJson.getString("type"));
        assertEquals("v=0", sdpJson.getString("sdp"));

        Method iceToJson = HostStreamActivity.class.getDeclaredMethod("iceToJson", IceCandidate.class);
        iceToJson.setAccessible(true);
        JSONObject iceJson = (JSONObject) iceToJson.invoke(host, new IceCandidate("0", 1, "candidate:abc"));
        assertEquals("0", iceJson.getString("sdpMid"));
        assertEquals(1, iceJson.getInt("sdpMLineIndex"));
        assertEquals("candidate:abc", iceJson.getString("candidate"));
    }

    @Test
    public void stream_view_sdpAndIceSerialization_containsExpectedFields() throws Exception {
        ViewStreamActivity view = new ViewStreamActivity();

        Method sdpToJson = ViewStreamActivity.class.getDeclaredMethod("sdpToJson", SessionDescription.class);
        sdpToJson.setAccessible(true);
        JSONObject sdpJson = (JSONObject) sdpToJson.invoke(
                view,
                new SessionDescription(SessionDescription.Type.ANSWER, "v=0-answer")
        );
        assertEquals("answer", sdpJson.getString("type"));
        assertEquals("v=0-answer", sdpJson.getString("sdp"));

        Method iceToJson = ViewStreamActivity.class.getDeclaredMethod("iceToJson", IceCandidate.class);
        iceToJson.setAccessible(true);
        JSONObject iceJson = (JSONObject) iceToJson.invoke(view, new IceCandidate("audio", 0, "candidate:def"));
        assertEquals("audio", iceJson.getString("sdpMid"));
        assertEquals(0, iceJson.getInt("sdpMLineIndex"));
        assertEquals("candidate:def", iceJson.getString("candidate"));
    }

    @Test
    public void data_sessionManager_tokenParsing_supportsJsonAndPlainFormats() throws Exception {
        JSONObject camelJson = new JSONObject().put("accessToken", "a1").put("refreshToken", "r1");
        JSONObject snakeJson = new JSONObject().put("access_token", "a2").put("refresh_token", "r2");
        JSONObject legacyJson = new JSONObject().put("token", "a3");

        assertEquals("a1", SessionManager.parseAccessToken(camelJson));
        assertEquals("a2", SessionManager.parseAccessToken(snakeJson));
        assertEquals("a3", SessionManager.parseAccessToken(legacyJson));
        assertEquals("plain-token", SessionManager.parseAccessToken("plain-token"));
        assertEquals("a2", SessionManager.parseAccessToken(snakeJson.toString()));
        assertEquals("r1", SessionManager.parseRefreshToken(camelJson));
        assertEquals("r2", SessionManager.parseRefreshToken(snakeJson.toString()));
        assertNull(SessionManager.parseRefreshToken("not-json"));
        assertNull(SessionManager.parseAccessToken((String) null));
    }

    @Test
    public void data_sessionManager_permissions_and_loginState_behaveAsExpected() {
        SessionManager sm = new SessionManager(ApplicationProvider.getApplicationContext());
        sm.clearSession();
        assertFalse(sm.isLoggedIn());
        assertFalse(sm.hasRefreshToken());
        assertEquals(Long.valueOf(0L), sm.getPermissions());

        long scope = PermissionBits.requires(PermissionBits.Role.CREATE_STREAM, PermissionBits.Role.CREATE_GAME);
        String payload = "{\"scope\":" + scope + "}";
        String jwt = "x." + Base64.getUrlEncoder().withoutPadding().encodeToString(payload.getBytes(StandardCharsets.UTF_8)) + ".y";
        sm.saveSession(jwt, "refresh-1", "tester", 77L, null);

        assertTrue(sm.isLoggedIn());
        assertTrue(sm.hasRefreshToken());
        assertEquals("tester", sm.getUsername());
        assertEquals(Long.valueOf(77L), sm.getUserId());
        assertTrue(sm.hasPermission(PermissionBits.Role.CREATE_STREAM));
        assertTrue(sm.hasPermission(PermissionBits.Role.CREATE_GAME));
        assertFalse(sm.hasPermission(PermissionBits.Role.DELETE_GAME));

        String accessOnly = "new-access";
        sm.saveAccessToken(accessOnly);
        assertEquals(accessOnly, sm.getAccessToken());

        sm.clearSession();
        assertFalse(sm.isLoggedIn());
        assertNull(sm.getAccessToken());
        assertNull(sm.getRefreshToken());
    }

    @Test
    public void homeActivity_helpers_returnFriendlyFallbacks() throws Exception {
        HomeActivity home = new HomeActivity();

        Method friendlyConnectionMessage = HomeActivity.class.getDeclaredMethod("friendlyConnectionMessage", int.class);
        friendlyConnectionMessage.setAccessible(true);
        assertEquals(
                "Can't connect to Big Leagues. Check your connection and try again.",
                friendlyConnectionMessage.invoke(home, -1)
        );
        assertEquals(
                "Your session expired. Please sign in again.",
                friendlyConnectionMessage.invoke(home, 401)
        );
        assertEquals(
                "You do not have permission to view this yet.",
                friendlyConnectionMessage.invoke(home, 403)
        );
        assertEquals(
                "Can't load this right now. Please try again.",
                friendlyConnectionMessage.invoke(home, 500)
        );
    }

    @Test
    public void game_modelsAndEnums_storeExpectedValues() {
        Game game = new Game(7L, 3L, 10L, 11L, "Gym", "2026-05-01", "19:00", "SCHEDULED", 0);
        assertEquals(7L, game.id);
        assertEquals(3L, game.leagueID);
        assertEquals("SCHEDULED", game.status);

        GameStat stat = new GameStat(1L, 7L, 2L, "points", 30);
        assertEquals(1L, stat.id);
        assertEquals(7L, stat.gameID);
        assertEquals("points", stat.statName);
        assertEquals(30, stat.statValue);

        GameStream stream = new GameStream(5L, "stream-5");
        assertEquals(5L, stream.id);
        assertEquals("stream-5", stream.streamId);

        assertEquals(0, GameStatus.IN_PROGRESS.getStatus());
        assertEquals(1, GameStatus.COMPLETED.getStatus());
        assertEquals(2, GameStatus.SCHEDULED.getStatus());
        assertEquals(4, GameStatus.CANCELLED.getStatus());

        assertEquals(0, GameStatType.TEAM1SCORE.getType());
        assertEquals(1, GameStatType.TEAM2SCORE.getType());
        assertEquals(2, GameStatType.POINTS.getType());
        assertEquals(3, GameStatType.ASSISTS.getType());
        assertEquals(4, GameStatType.MINUTES_PLAYED.getType());
    }
}
