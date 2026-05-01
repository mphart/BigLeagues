package com.bigleagues.bet.model;

public class Bet {

    long betId;
    String statname;
    long statId;
    int amount;
    boolean completed;

    public Bet(long betId, String statname, long statId, int amount, boolean completed) {
        this.betId = betId;
        this.statname = statname;
        this.statId = statId;
        this.amount = amount;
        this.completed = completed;
    }

    public long getBetId() {
        return betId;
    }

    public String getStatname() {
        return statname;
    }

    public long getStatId() {
        return statId;
    }

    public int getAmount() {
        return amount;
    }

    public boolean isCompleted() {
        return completed;
    }

}
