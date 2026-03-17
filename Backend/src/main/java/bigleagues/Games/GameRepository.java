package bigleagues.Games;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
public interface GameRepository extends JpaRepository<Game, Long> {
    List<Game> findAllByLeague_Id(Long leagueID);
    Game findByGameID(Long gameID);

    List<Game> findAllByTimeAfter(Instant now);

    List<Game> findAllByStatus(GameStatus status);
}
