package bigleagues.stats;
/**
 * Repo class for Game Statistics
 * @author Dylan Kramer
 */

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface GameStatRepository extends JpaRepository<GameStat, Long> {
    List<GameStat> findAllByGame_GameID(Long gameID);
    List<GameStat> findAllByUser_Id(Long userID);
    List<GameStat> findAllByGame_GameIDAndUser_Id(Long gameID, Long userID);
    List<GameStat> findAllByGame_GameIDAndUserIsNull(Long gameID);
    GameStat findByStatID(Long statID);
    boolean existsByGame_GameIDAndUser_IdAndStatName(Long gameID, Long userID, String statName);
    boolean existsByGame_GameIDAndUserIsNullAndStatName(Long gameID, String statName);
}