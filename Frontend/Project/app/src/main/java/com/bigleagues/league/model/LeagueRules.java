package com.bigleagues.league.model;

public class LeagueRules {
    public final int gameLength;
    public final int playersPerTeam;
    public final int minPlayerstoPlay;
    public final boolean overtimeAllowed;
    public final int maxTeams;
    public final String updatedAt;

    public LeagueRules(
            int gameLength,
            int playersPerTeam,
            int minPlayerstoPlay,
            boolean overtimeAllowed,
            int maxTeams,
            String lastUpdate
    ) {
        this.gameLength = gameLength;
        this.playersPerTeam = playersPerTeam;
        this.minPlayerstoPlay = minPlayerstoPlay;
        this.overtimeAllowed = overtimeAllowed;
        this.maxTeams = maxTeams;
        this.updatedAt = lastUpdate;
    }
}
