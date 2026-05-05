package com.bigleagues.data;

import android.net.Uri;

/**
 * These specify the endpoints for the app
 */
public class ApiEndpoints {
    public static final String MOCK_BASE_URL = "http://10.0.2.2:"; // emulator -> localhost
    public static final String BASE_URL = "http://coms-3090-020.class.las.iastate.edu:";
//    public static final String BASE_URL = "http://bangab.vpn.iastate.edu:";  Brady computer
    public static final String PORT = "8080";
    public static final String LEAGUE = "/league";
    public static final String TEAM = "/team";
    public static final String USER = "/user";

    public static final String AUTH_TOKEN_URL = BASE_URL + PORT + "/auth/tok";
    public static final String AUTH_REFRESH_TOKEN_URL = BASE_URL + PORT + "/auth/refresh";
    public static final String AUTH_USER_URL = BASE_URL + PORT + "/user";

    public static final String URL_SIGNUP = BASE_URL + PORT + "/user";

    public static final String GET_GAMES_ARRAY = BASE_URL + PORT + "/games/league/";
    public static final String GET_GAME_URL = BASE_URL + PORT + "/games/";
    public static final String UPDATE_GAME_URL = BASE_URL + PORT + "/games/";
    public static final String DELETE_GAME_URL = BASE_URL + PORT + "/games/";
    public static final String POST_GAME_URL = BASE_URL + PORT + "/games";

    public static final String POST_STATS_URL = BASE_URL + PORT + "/stats";
    public static final String GET_GAME_STATS_URL = BASE_URL + PORT + "/stats/game/";
    public static final String GET_USER_STATS_URL = BASE_URL + PORT + "/stats/users/";
    public static final String UPDATE_STATS_URL = BASE_URL + PORT + "/stats/";
    public static final String DELETE_STATS_URL = BASE_URL + PORT + "/stats/";

    public static final String WS_URL = "ws://coms-3090-020.class.las.iastate.edu:8080";
    public static final String WS_MOCK = "ws://grant.misc.iastate.edu:8080";
    public static final String AI_STREAM_URL = BASE_URL + PORT + "/api/ai/chat/stream";
    public static final String AI_RESET_URL = BASE_URL + PORT + "/api/ai/chat";

    public static String leagueById(long id) {
        return BASE_URL + PORT + LEAGUE + "/" + id;
    }
    public static String leagues() {
        return BASE_URL + PORT + "/leagues";
    }
    public static String myLeagues() {
        return BASE_URL + PORT + "/me/leagues";
    }
    public static String mockLeagueById(long id) {
        return MOCK_BASE_URL + PORT + LEAGUE+ "/" + id;
    }
    public static String teamById(long id) {
        return BASE_URL + PORT + TEAM + "/" + id;
    }
    public static String myTeams() {
        return BASE_URL + PORT + "/me/teams";
    }
    public static String teamByName(String teamName) {
        return BASE_URL + PORT + TEAM + "/" + Uri.encode(teamName);
    }
    public static String userById(long id) {
        return BASE_URL + PORT + USER + "/" + id;
    }
    public static String mockUserById(long id) {
        return MOCK_BASE_URL + PORT + USER + "/" + id;
    }
    public static String leagueRules(long leagueId) {
        return BASE_URL + PORT + LEAGUE + "/" + leagueId + "/rules";
    }
    public static String leagueTeams(long leagueId) {
        return BASE_URL + PORT + LEAGUE + "/" + leagueId + "/teams";
    }
    public static String leagueRule(long leagueId) {
        return BASE_URL + PORT + LEAGUE + "/" + leagueId + "/rule";
    }
    public static String leagueRuleById(long leagueId, long ruleId) {
        return BASE_URL + PORT + LEAGUE + "/" + leagueId + "/rule/" + ruleId;
    }
    public static String getStreamingIdUrl(long lid){return BASE_URL + PORT + "/league/" + lid + "/stream";}
    public static String getViewingTokenUrl(long lid, String sid){return BASE_URL + PORT + "/league/" + lid + "/stream/" + sid;}
    public static String getStreamingUrl(long lid, String sid, String token){return BASE_URL + PORT + "/league/" + lid + "/stream/" + sid + "/data/" + token;}
    public static String getGameStreamsUrl(long gid){return BASE_URL + PORT + "/game/" + gid + "/streams";}
}
