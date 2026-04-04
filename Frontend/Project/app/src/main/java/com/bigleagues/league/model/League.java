package com.bigleagues.league.model;
import androidx.annotation.NonNull;

import java.util.List;

public class League {

    // Required fields (for POST)
    public String name;
    public String sport;
    public String state;
    public int zipcode;
    public Long commissionerId;

    // Object returned by backend
    public User commissioner;

    // Optional fields
    public Long id;
    public String location;
    public Integer season;
    public Integer teamCount;
    public Integer memberCount;
    public List<Integer> teamIds;
    public String createdAt;
    public LeagueRules rules;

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
     * Ensure commissionerId exists even if we only received commissioner object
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