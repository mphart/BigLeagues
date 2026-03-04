package bigleagues.Games;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface GameRepository extends JpaRepository<Game, Long> {
    List<Game> findAllByLeagueID(Long leagueID);
    Game findByGameID(Long gameID);

    Game findByStatus(String status);
}
