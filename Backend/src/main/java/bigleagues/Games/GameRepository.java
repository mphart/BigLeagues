package bigleagues.Games;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface GameRepository extends JpaRepository<Game, Long> {
    List<Game> findByLeagueId(Long leagueId);   // ready for when Leagues exist

    List<Game> findByStatus(String status);
}
