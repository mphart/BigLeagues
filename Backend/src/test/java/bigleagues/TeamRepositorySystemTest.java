package bigleagues;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import bigleagues.teams.Team;
import bigleagues.teams.TeamRepository;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Transactional
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@ActiveProfiles("test")
public class TeamRepositorySystemTest {
    @Autowired
    private TeamRepository teamRepository;

    private static final String TEAM_NAME = "Multiple Scoregasms";

    @BeforeEach
    void setup() {
        teamRepository.deleteAll();
        seedTeam(TEAM_NAME);
    }

    private Team seedTeam(String name) {
        Team team = new Team();
        team.setName(name);
        team.setSport("thing");

        return teamRepository.save(team);
    }

    @Test
    @Order(1)
    void testFindByNameIgnoreCase() {
        Team found = teamRepository.findByNameIgnoreCase("mUltiPle sCoRegAsMs");

        assertNotNull(found, "Team should be found regardless of case");
        assertEquals(TEAM_NAME, found.getName(), "The exact name should match the database record");
    }

    @Test
    @Order(2)
    void testDeleteByName() {
        String doomedTeam = "Dixon Cider";
        seedTeam(doomedTeam);

        assertNotNull(teamRepository.findByNameIgnoreCase(doomedTeam));

        teamRepository.deleteByName(doomedTeam);

        assertNull(teamRepository.findByNameIgnoreCase(doomedTeam), "The team should be deleted");
    }
}
