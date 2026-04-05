package com.bigleagues.game.model;

public class Game {

    public long team1ID;
    public long team2ID;
    public String location;
    public String date;
    public String time;
    public String status;
    public int result;

    public Game(
            long team1ID,
            long team2ID,
            String location,
            String date,
            String time,
            String status,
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
