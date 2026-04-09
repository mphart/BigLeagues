package com.bigleagues.game.model;

public enum GameStatType {
    TEAM1SCORE(0),
    TEAM2SCORE(1),
    POINTS(2),
    ASSISTS(3),
    MINUTES_PLAYED(4);

    private int type;
    private GameStatType(int s){this.type = s;}
    public int getType(){return this.type;}
}
