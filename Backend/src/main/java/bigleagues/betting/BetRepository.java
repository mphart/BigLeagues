package bigleagues.betting;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * @author Dylan Kramer
 */
@Repository
public interface BetRepository extends JpaRepository<Bet, Long> {

    // All bets placed by a user, newest first.
    List<Bet> findAllByUser_IdOrderByPlacedAtDesc(Long userId);

    // All bets on a specific game — used for settling and required-stats calculation. */
    List<Bet> findAllByGame_GameID(Long gameId);

    // All PENDING bets on a specific game — used for settlement.
    List<Bet> findAllByGame_GameIDAndStatus(Long gameId, BetStatus status);

    // Prevent double-betting the same market on the same game.
    boolean existsByUser_IdAndGame_GameIDAndBetTypeAndTargetTeamId(
            Long userId, Long gameId, BetType betType, Long targetTeamId);

    boolean existsByUser_IdAndGame_GameIDAndBetTypeAndTargetPlayer_IdAndStatNameAndStatDirection(
            Long userId, Long gameId, BetType betType, Long targetPlayerId, String statName, StatDirection direction);
}