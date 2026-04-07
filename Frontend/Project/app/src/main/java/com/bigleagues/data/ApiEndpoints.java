package com.bigleagues.data;

import android.net.Uri;

public class ApiEndpoints {
    public static final String MOCK_BASE_URL = "http://10.0.2.2:8080"; // emulator -> localhost
    public static final String BASE_URL = "http://coms-3090-020.class.las.iastate.edu:8080";
    public static final String LEAGUE = "/league";
    public static final String TEAM = "/team";
    public static final String USER = "/user";
    public static final String GAME = "/game";

    public static final String GET_GAMES_ARRAY = "http://coms-3090-020.class.las.iastate.edu:8080/games/league/";
    public static final String GET_GAME_URL = "http://coms-3090-020.class.las.iastate.edu:8080/games/";
    public static final String UPDATE_GAME_URL = "http://coms-3090-020.class.las.iastate.edu:8080/games/";
    public static final String DELETE_GAME_URL = "http://coms-3090-020.class.las.iastate.edu:8080/games/";
    public static final String GAMES_POST_URL = "http://coms-3090-020.class.las.iastate.edu:8080/games";

    public static String leagueById(long id) {
        return BASE_URL + LEAGUE + "/" + id;
    }
    public static String mockLeagueById(long id) {
        return MOCK_BASE_URL + LEAGUE+ "/" + id;
    }
    public static String teamById(long id) {
        return BASE_URL + TEAM + "/" + id;
    }
    public static String teamByName(String teamName) {
        return BASE_URL + TEAM + "/" + Uri.encode(teamName);
    }
    public static String userById(long id) {
        return BASE_URL + USER + "/" + id;
    }
    public static String mockUserById(long id) {
        return MOCK_BASE_URL + USER + "/" + id;
    }
    public static String leagueRules(long leagueId) {
        return BASE_URL + LEAGUE + "/" + leagueId + "/rules";
    }
    public static String leagueRule(long leagueId) {
        return BASE_URL + LEAGUE + "/" + leagueId + "/rule";
    }
    public static String leagueRuleById(long leagueId, long ruleId) {
        return BASE_URL + LEAGUE + "/" + leagueId + "/rule/" + ruleId;
    }
}
