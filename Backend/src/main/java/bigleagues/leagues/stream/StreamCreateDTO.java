package bigleagues.leagues.stream;

import bigleagues.leagues.stream.Stream.GameStatus;

import java.time.Instant;

public record StreamCreateDTO(
    Long gameId,
    Instant actualStartTime,
    Instant endTime
) {}

