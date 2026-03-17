package bigleagues.teams;

import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TeamRepository {
    List<Team> findAllTeams();

    Team findTeamByName(String name);

    Team findTeamById(Long id);

    void deleteTeamById(Long id);

    void deleteTeamByName(String name);
}
