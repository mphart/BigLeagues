package bigleagues.games;

import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
public interface GameRepository extends JpaRepository<Game, Long> {
  List<Game> findAllByLeagueID(Long leagueID);

  Game findByGameID(Long gameID);

  List<Game> findAllByTimeAfter(Instant now);

  @Query("SELECT g FROM Game g WHERE g.time > :time AND (g.team1ID = :userId OR g.team2ID = :userId)")
  List<Game> findAllByTimeAfterUserId(@Param("time") Instant time, @Param("userId") Long userId);

  List<Game> findAllByStatus(GameStatus status);
}
