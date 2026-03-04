package com.bigleagues.league.model;

import java.util.List;

public class League {
    public final String id;
    public final String name;
    public final String area; // less specific like state + zipcode
    public final String location; // more specific could be used to autofill when creating a game
    public final int season;
    public final int teamCount;
    public final int memberCount;
    public final String commissionerId;
    public final List<Integer> teamIds;
    public final String createdAt;
    public final LeagueRules rules;

    public League(
            String id,
            String name,
            String area,
            String location,
            int season,
            int teamCount,
            int memberCount,
            String commissionerId,
            List<Integer> teamIds,
            String createdAt,
            LeagueRules rules
    ) {
        this.id = id;
        this.name = name;
        this.area = area;
        this.location = location;
        this.season = season;
        this.teamCount = teamCount;
        this.memberCount = memberCount;
        this.commissionerId = commissionerId;
        this.teamIds = teamIds;
        this.createdAt = createdAt;
        this.rules = rules;
    }

}
