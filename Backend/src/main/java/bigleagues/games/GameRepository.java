package bigleagues.games;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
public interface GameRepository extends JpaRepository<Game, Long> {
  List<Game> findAllByLeagueID(Long leagueID);

  Game findByGameID(Long gameID);

  List<Game> findAllByTimeAfter(Instant now);

  List<Game> findAllByTimeAfterUserId(Instant now, Long userId);

  List<Game> findAllByStatus(GameStatus status);
}
