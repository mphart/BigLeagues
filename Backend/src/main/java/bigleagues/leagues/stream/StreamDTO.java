package bigleagues.leagues.stream;

import bigleagues.leagues.stream.Stream.GameStatus;

import java.time.Instant;

public record StreamDTO(
    String id,
    String leagueId,
    String gameId,
    Long owner,

    GameStatus status,
    Long clockTime,

    Instant actualStartTime,
    Instant endTime) {
}
