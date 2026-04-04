package com.bigleagues.league.model;

import java.util.List;

/**
 * Data model representing the set of rules and configuration for a league.
 * Includes structured settings like game length and player counts, as well as a list of descriptive rules.
 */
public class LeagueRules {
    /** Duration of a standard game in minutes or periods. */
    public final int gameLength;
    /** Number of players per team on the field/court. */
    public final int playersPerTeam;
    /** Minimum number of players required for a team to play a match. */
    public final int minPlayerstoPlay;
    /** Whether overtime is allowed if a game ends in a draw. */
    public final boolean overtimeAllowed;
    /** Maximum number of teams allowed in the league. */
    public final int maxTeams;
    /** Timestamp of the last update to the rules. */
    public final String updatedAt;
    /** A list of descriptive rules (rule book). */
    public final List<LeagueRuleText> ruleBook;

    /**
     * Constructs a new LeagueRules object.
     * @param gameLength Game duration.
     * @param playersPerTeam Players per team.
     * @param minPlayerstoPlay Minimum players to play.
     * @param overtimeAllowed Overtime flag.
     * @param maxTeams Maximum teams.
     * @param lastUpdate Last update timestamp.
     * @param ruleBook List of rules.
     */
    public LeagueRules(
            int gameLength,
            int playersPerTeam,
            int minPlayerstoPlay,
            boolean overtimeAllowed,
            int maxTeams,
            String lastUpdate,
            List<LeagueRuleText> ruleBook
    ) {
        this.gameLength = gameLength;
        this.playersPerTeam = playersPerTeam;
        this.minPlayerstoPlay = minPlayerstoPlay;
        this.overtimeAllowed = overtimeAllowed;
        this.maxTeams = maxTeams;
        this.updatedAt = lastUpdate;
        this.ruleBook = ruleBook;
    }
}