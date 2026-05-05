package bigleagues.leagues;

import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface LeagueMemberRepository extends JpaRepository<LeagueMember, Long> {
  @Query("SELECT lm.league FROM LeagueMember lm WHERE lm.user.id = :userId")
  List<League> findAllLeaguesByUserId(@Param("userId") Long userId);

  boolean existsByLeague_Id_AndUser_Id(Long leagueId, Long userId);

  Optional<LeagueMember> findByLeague_IdAndUser_Id(Long leagueId, Long userId);
}
