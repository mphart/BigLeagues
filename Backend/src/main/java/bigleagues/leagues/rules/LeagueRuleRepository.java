
package bigleagues.leagues.rules;

import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import bigleagues.leagues.League;

import java.util.List;

public interface LeagueRuleRepository extends JpaRepository<LeagueRule, Long> {
  List<LeagueRule> findByLeague(League league);
}
