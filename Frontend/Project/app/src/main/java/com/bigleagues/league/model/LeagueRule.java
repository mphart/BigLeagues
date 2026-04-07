package com.bigleagues.league.model;

/**
 * Simplified data model that mirrors the backend league rule entity.
 */
public class LeagueRule {
    /** Unique identifier for the rule. */
    public Long id;
    /** Reference to the league this rule belongs to. */
    public League league;
    /** The rule text. */
    public String rule;
}
