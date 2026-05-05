package bigleagues.betting;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * @author Dylan Kramer
 */
@Repository
public interface GameLineRepository extends JpaRepository<GameLine, Long> {
    Optional<GameLine> findByGame_GameID(Long gameId);
}