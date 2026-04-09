package com.bigleagues.game.model;

public class GameStat {

    public long id;
    public long gameID;
    public long userID;
    public String statName;
    public int statValue;

    public GameStat(
            long id,
            long gameID,
            long userID,
            String statName,
            int statValue
    ){
        this.id = id;
        this.gameID = gameID;
        this.userID = userID;
        this.statName = statName;
        this.statValue = statValue;
    }
}
