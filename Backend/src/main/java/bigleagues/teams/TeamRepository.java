package bigleagues.teams;

import bigleagues.leagues.League;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TeamRepository extends JpaRepository<Team, Long> {
    Team findByNameIgnoreCase(String name);
    void deleteByName(String name);
    List<Team> findAllByLeagueId(Long id);
}
