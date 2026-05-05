package com.bigleagues.bet.model;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Betting markets for a game, as returned by {@code GET /betting/lines/{gameId}}.
 */
public class BettingLine {

    private final long gameId;
    private final Double team1Spread;
    private final Integer team1MoneyLine;
    private final Integer team2MoneyLine;
    /** Keys such as {@code "42_points"} mapping to the posted line (e.g. over/under total). */
    private final Map<String, Double> playerStatLines;

    public BettingLine(
            long gameId,
            Double team1Spread,
            Integer team1MoneyLine,
            Integer team2MoneyLine,
            Map<String, Double> playerStatLines
    ) {
        this.gameId = gameId;
        this.team1Spread = team1Spread;
        this.team1MoneyLine = team1MoneyLine;
        this.team2MoneyLine = team2MoneyLine;
        this.playerStatLines = playerStatLines != null
                ? Collections.unmodifiableMap(new HashMap<>(playerStatLines))
                : Collections.emptyMap();
    }

    public long getGameId() {
        return gameId;
    }

    public Double getTeam1Spread() {
        return team1Spread;
    }

    public Integer getTeam1MoneyLine() {
        return team1MoneyLine;
    }

    public Integer getTeam2MoneyLine() {
        return team2MoneyLine;
    }

    public Map<String, Double> getPlayerStatLines() {
        return playerStatLines;
    }
}
