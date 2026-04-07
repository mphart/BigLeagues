package com.bigleagues.league.model;
import androidx.annotation.NonNull;

import java.util.List;

/**
 * Data model representing a sports league.
 * Contains information about the league's name, sport, location, commissioner, and rules.
 * This class is used for both sending league data to the server and receiving it.
 */
public class League {

    /** The name of the league. Required for creation. */
    public String name;
    /** The sport played in the league. Required for creation. */
    public String sport;
    /** The state where the league is located. Required for creation. */
    public String state;
    /** The zipcode where the league is based. Required for creation. */
    public int zipcode;
    /** The ID of the user who is the commissioner. Required for creation. */
    public Long commissionerId;

    /** The {@link User} object representing the commissioner, returned by the backend. */
    public User commissioner;

    /** The unique identifier for the league. */
    public Long id;
    /** Optional field for a more specific location description. */
    public String location;
    /** Optional field representing the current season number or year. */
    public Integer season;
    /** Optional field for the total number of teams in the league. */
    public Integer teamCount;
    /** Optional field for the total number of members in the league. */
    public Integer memberCount;
    /** Optional list of team IDs associated with this league. */
    public List<Integer> teamIds;
    /** Optional timestamp string of when the league was created. */
    public String createdAt;
    /** Optional list of textual rules associated with this league. */
    public List<String> rules;

    /**
     * Constructs a new League object with required fields.
     * @param name The league name.
     * @param sport The sport.
     * @param state The state.
     * @param zipcode The zipcode.
     * @param commissionerId The commissioner's user ID.
     */
    public League(
            String name,
            String sport,
            String state,
            int zipcode,
            Long commissionerId
    ) {
        this.name = name;
        this.sport = sport;
        this.state = state;
        this.zipcode = zipcode;
        this.commissionerId = commissionerId;
    }

    /**
     * Ensures a commissioner ID is returned, checking both the explicit ID field
     * and the ID within the commissioner object if available.
     * @return The commissioner's user ID, or null if not found.
     */
    public Long getCommissionerId() {
        if (commissionerId != null) return commissionerId;
        if (commissioner != null) return commissioner.id;
        return null;
    }

    @NonNull
    @Override
    public String toString() {
        return "League{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", sport='" + sport + '\'' +
                ", commissionerId=" + getCommissionerId() +
                '}';
    }
}
