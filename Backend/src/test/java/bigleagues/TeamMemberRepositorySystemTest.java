package bigleagues;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import bigleagues.teams.Team;
import bigleagues.teams.TeamRepository;
import bigleagues.teams.TeamMember;
import bigleagues.teams.TeamMemberRepository;
import bigleagues.users.User;
import bigleagues.users.UserRepository;
import bigleagues.users.Password;
import bigleagues.auth.RefreshTokenRepository;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Transactional
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@ActiveProfiles("test")
public class TeamMemberRepositorySystemTest {
/*
    @Autowired
    private TeamMemberRepository teamMemberRepository;

    @Autowired
    private TeamRepository teamRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    private User hughJass;
    private User mikeHunt;
    private Team masterBatters;
    private Team ballsOfDuty;

    @BeforeEach
    void setup() {
        refreshTokenRepository.deleteAll();
        teamMemberRepository.deleteAll();
        teamRepository.deleteAll();
        userRepository.deleteAll();

        hughJass = seedUser("Hugh_Jass", "hugh@jass.com");
        mikeHunt = seedUser("Mike_Hunt", "mike@hunt.com");

        masterBatters = seedTeam("Master Batters");
        ballsOfDuty = seedTeam("Balls of Duty");

        seedTeamMember(masterBatters, hughJass);
        seedTeamMember(masterBatters, mikeHunt);
        seedTeamMember(ballsOfDuty, hughJass);
    }

    @Test
    @Order(1)
    void testExistsByTeamIdAndUserId() {
        assertTrue(teamMemberRepository.existsByTeam_IdAndUser_Id(masterBatters.getId(), hughJass.getId()),
                "Hugh Jass should be on the Master Batters");

        assertFalse(teamMemberRepository.existsByTeam_IdAndUser_Id(ballsOfDuty.getId(), mikeHunt.getId()),
                "Mike Hunt is NOT on Balls of Duty");
    }

    @Test
    @Order(2)
    void testFindByTeamIdAndUserId() {
        Optional<TeamMember> membership = teamMemberRepository.findByTeam_IdAndUser_Id(masterBatters.getId(), mikeHunt.getId());

        assertTrue(membership.isPresent(), "Should find Mike Hunt's membership record");
        assertEquals(mikeHunt.getId(), membership.get().getUser().getId());
        assertEquals(masterBatters.getId(), membership.get().getTeam().getId());
    }

    @Test
    @Order(3)
    void testFindAllByTeamId() {
        List<TeamMember> members = teamMemberRepository.findAllByTeam_Id(masterBatters.getId());

        assertEquals(2, members.size(), "Master Batters should have 2 members");
    }

    @Test
    @Order(4)
    void testFindAllByUserId() {
        List<TeamMember> hughsTeams = teamMemberRepository.findAllByUser_Id(hughJass.getId());
        List<TeamMember> mikesTeams = teamMemberRepository.findAllByUser_Id(mikeHunt.getId());

        assertEquals(2, hughsTeams.size(), "Hugh Jass is playing for 2 teams");
        assertEquals(1, mikesTeams.size(), "Mike Hunt is playing for 1 team");
    }

    @Test
    @Order(5)
    void testFindAllTeamsByUserId() {
        List<Team> hughsActualTeams = teamMemberRepository.findAllTeamsByUserId(hughJass.getId());

        assertEquals(2, hughsActualTeams.size(), "Should return the actual Team entities Hugh belongs to");
        assertTrue(hughsActualTeams.stream().anyMatch(t -> t.getName().equals("Master Batters")));
        assertTrue(hughsActualTeams.stream().anyMatch(t -> t.getName().equals("Balls of Duty")));
    }

    private User seedUser(String username, String email) {
        User u = new User();
        u.setUsername(username);
        u.setEmail(email);
        u.setPermissions(0L);
        Password p = new Password();
        p.setPassword("securefart123");
        u.setPassword(p);
        return userRepository.save(u);
    }

    private Team seedTeam(String name) {
        Team t = new Team();
        t.setName(name);
        return teamRepository.save(t);
    }

    private TeamMember seedTeamMember(Team team, User user) {
        TeamMember tm = new TeamMember();
        tm.setTeam(team);
        tm.setUser(user);
        return teamMemberRepository.save(tm);
    }
  */
}
