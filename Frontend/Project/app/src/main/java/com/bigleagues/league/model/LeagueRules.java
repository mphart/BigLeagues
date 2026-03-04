package com.bigleagues.league.model;

public class LeagueRules {
    public final int gameTime;
    public final int playersPerTeam;
    public final int minPlayerstoPlay;
    public final boolean overtimeAllowed;
    public final int maxTeams;
    public final String updatedAt;

    public LeagueRules(
            int gameTime,
            int playersPerTeam,
            int minPlayertoPlay,
            boolean overtimeAllowed,
            int maxTeams,
            String lastUpdate
    ) {
        this.gameTime = gameTime;
        this.playersPerTeam = playersPerTeam;
        this.minPlayerstoPlay = minPlayertoPlay;
        this.overtimeAllowed = overtimeAllowed;
        this.maxTeams = maxTeams;
        this.updatedAt = lastUpdate;
    }
}
