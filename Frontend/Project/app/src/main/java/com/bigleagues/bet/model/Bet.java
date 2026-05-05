package com.bigleagues.bet.model;

public class Bet {

    long betId;
    String statname;
    long gameId;
    long statId;
    int amount;
    String status;
    long teamId;
    long playerId;
    /** Backend payload for {@code betType=PLAYER_STAT}. */
    String playerStatName;
    /** Backend payload for {@code betType=PLAYER_STAT} (e.g. OVER/UNDER). */
    String playerStatDirection;

    public Bet(long betId, String statname, long statId, int amount, String completed, long gameId, long teamId, long playerId) {
        this.betId = betId;
        this.statname = statname;
        this.statId = statId;
        this.amount = amount;
        this.status = completed;
        this.gameId = gameId;
        this.teamId = teamId;
        this.playerId = playerId;
        this.playerStatName = null;
        this.playerStatDirection = null;
    }

    public Bet(
            long betId,
            String statname,
            long statId,
            int amount,
            String completed,
            long gameId,
            long teamId,
            long playerId,
            String playerStatName,
            String playerStatDirection
    ) {
        this.betId = betId;
        this.statname = statname;
        this.statId = statId;
        this.amount = amount;
        this.status = completed;
        this.gameId = gameId;
        this.teamId = teamId;
        this.playerId = playerId;
        this.playerStatName = playerStatName;
        this.playerStatDirection = playerStatDirection;
    }

    public long getBetId() {
        return betId;
    }
    public long getGameId() { return gameId; }
    public String getStatName() {
        return statname;
    }
    public long getStatId() {
        return statId;
    }
    public int getAmount() {
        return amount;
    }
    public long getTeamId() { return teamId; }
    public long getPlayerId() { return playerId; }
    public String getStatus() {
        return status;
    }

    public String getPlayerStatName() {
        return playerStatName;
    }

    public String getPlayerStatDirection() {
        return playerStatDirection;
    }
}
