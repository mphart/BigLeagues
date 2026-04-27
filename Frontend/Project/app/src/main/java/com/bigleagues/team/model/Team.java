package com.bigleagues.team.model;

import androidx.annotation.NonNull;

/**
 * Data model representing a team returned by the backend.
 */
public class Team {

    /** The unique identifier for the team. */
    public Long id;
    /** The team's display name returned by the backend. */
    public String name;
    /** The sport played by the team. */
    public String sport;
    /** The ID of the league this team belongs to. */
    public Long leagueId;

    /**
     * Constructs a new Team object.
     * @param id The unique team ID.
     * @param name The team name.
     * @param sport The team sport.
     * @param leagueId The league ID this team belongs to.
     */
    public Team(Long id, String name, String sport, Long leagueId) {
        this.id = id;
        this.name = name;
        this.sport = sport;
        this.leagueId = leagueId;
    }

    @NonNull
    @Override
    public String toString() {
        return "Team{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", sport='" + sport + '\'' +
                ", leagueId=" + leagueId +
                '}';
    }
}
