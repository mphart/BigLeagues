package com.bigleagues.game.model;

public class Game {

    long team1ID;
    long team2ID;
    String location;
    String date;
    String time;
    int status;
    int result;

    public Game(
            long team1ID,
            long team2ID,
            String location,
            String date,
            String time,
            int status,
            int result
    ){
        this.team1ID = team1ID;
        this.team2ID = team2ID;
        this.location = location;
        this.date = date;
        this.time = time;
        this.status = status;
        this.result = result;
    }
}
