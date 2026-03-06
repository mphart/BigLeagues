package com.bigleagues.league.model;

import java.util.List;

public class League {

    // Required fields
    public String name;
    public String sport;
    public String state;
    public int zipcode;
    public Long commissionerId;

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

}