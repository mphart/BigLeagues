package bigleagues;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import bigleagues.auth.RefreshTokenRepository;
import bigleagues.leagues.League;
import bigleagues.leagues.LeagueRepository;
import bigleagues.leagues.rules.LeagueRule;
import bigleagues.leagues.rules.LeagueRuleRepository;
import bigleagues.teams.Team;
import bigleagues.teams.TeamMember;
import bigleagues.teams.TeamMemberRepository;
import bigleagues.teams.TeamRepository;
import bigleagues.users.Password;
import bigleagues.users.PasswordRepository;
import bigleagues.users.User;
import bigleagues.users.UserRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Transactional
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@ActiveProfiles("test")
public class AdditionalRepositoriesSystemTest {

    @Autowired
    private TeamRepository teamRepository;

    @Autowired
    private TeamMemberRepository teamMemberRepository;

    @Autowired
    private LeagueRepository leagueRepository;

    @Autowired
    private LeagueRuleRepository leagueRuleRepository;

    @Autowired
    private PasswordRepository passwordRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    private User hughJass;
    private User mikeHunt;
    private League saltyLeague;
    private Team masterBatters;
    private Team ballsOfDuty;

    @BeforeEach
    void setup() {
        refreshTokenRepository.deleteAll();
        leagueRuleRepository.deleteAll();
        teamMemberRepository.deleteAll();
        teamRepository.deleteAll();
        leagueRepository.deleteAll();
        userRepository.deleteAll();

        hughJass = seedUser("Hugh_Jass", "hugh@jass.com");
        mikeHunt = seedUser("Mike_Hunt", "mike@hunt.com");
        saltyLeague = seedLeague("The Salty Spitoon", hughJass);

        masterBatters = seedTeam("Master Batters", saltyLeague);
        ballsOfDuty = seedTeam("Balls of Duty", saltyLeague);

        seedTeamMember(masterBatters, hughJass);
        seedTeamMember(masterBatters, mikeHunt);
        seedTeamMember(ballsOfDuty, hughJass);
    }

    // ---------- TeamMemberRepository ----------

    @Test
    @Order(1)
    void testTeamMember_existsByTeamIdAndUserId_true() {
        assertTrue(teamMemberRepository.existsByTeam_IdAndUser_Id(masterBatters.getId(), hughJass.getId()));
    }

    @Test
    @Order(2)
    void testTeamMember_existsByTeamIdAndUserId_false() {
        assertFalse(teamMemberRepository.existsByTeam_IdAndUser_Id(ballsOfDuty.getId(), mikeHunt.getId()));
    }

    @Test
    @Order(3)
    void testTeamMember_findByTeamIdAndUserId_present() {
        Optional<TeamMember> tm = teamMemberRepository.findByTeam_IdAndUser_Id(
                masterBatters.getId(), mikeHunt.getId());
        assertTrue(tm.isPresent());
        assertEquals(mikeHunt.getId(), tm.get().getUser().getId());
    }

    @Test
    @Order(4)
    void testTeamMember_findByTeamIdAndUserId_absent() {
        Optional<TeamMember> tm = teamMemberRepository.findByTeam_IdAndUser_Id(
                ballsOfDuty.getId(), mikeHunt.getId());
        assertTrue(tm.isEmpty());
    }

    @Test
    @Order(5)
    void testTeamMember_findAllByTeamId() {
        List<TeamMember> members = teamMemberRepository.findAllByTeam_Id(masterBatters.getId());
        assertEquals(2, members.size(), "Master Batters should have 2 members");
    }

    @Test
    @Order(6)
    void testTeamMember_findAllByUserId() {
        List<TeamMember> hughsTeams = teamMemberRepository.findAllByUser_Id(hughJass.getId());
        List<TeamMember> mikesTeams = teamMemberRepository.findAllByUser_Id(mikeHunt.getId());
        assertEquals(2, hughsTeams.size(), "Hugh is on 2 teams");
        assertEquals(1, mikesTeams.size(), "Mike is on 1 team");
    }

    // ---------- TeamRepository ----------

    @Test
    @Order(7)
    void testTeam_findByNameIgnoreCase_present() {
        Team found = teamRepository.findByNameIgnoreCase("master BATTERS");
        assertNotNull(found);
        assertEquals(masterBatters.getId(), found.getId());
    }

    @Test
    @Order(8)
    void testTeam_findByNameIgnoreCase_absent() {
        Team ghost = teamRepository.findByNameIgnoreCase("Imaginary Squad");
        assertNull(ghost);
    }

    @Test
    @Order(9)
    void testTeam_findAllByLeagueId() {
        List<Team> inLeague = teamRepository.findAllByLeagueId(saltyLeague.getId());
        assertEquals(2, inLeague.size(), "Both teams belong to Salty league");
    }

    @Test
    @Order(10)
    void testTeam_findAllByLeagueId_emptyForUnknownLeague() {
        List<Team> nothing = teamRepository.findAllByLeagueId(99999999L);
        assertTrue(nothing.isEmpty());
    }

    // ---------- LeagueRuleRepository ----------

    @Test
    @Order(11)
    void testLeagueRule_findByLeague_returnsAllForLeague() {
        leagueRuleRepository.save(new LeagueRule(saltyLeague, "No Weenies Allowed"));
        leagueRuleRepository.save(new LeagueRule(saltyLeague, "Bowl of nails for breakfast"));

        List<LeagueRule> rules = leagueRuleRepository.findByLeague(saltyLeague);
        assertEquals(2, rules.size());
    }

    @Test
    @Order(12)
    void testLeagueRule_findByLeague_emptyForLeagueWithNoRules() {
        League other = seedLeague("Empty Rules League", hughJass);
        List<LeagueRule> rules = leagueRuleRepository.findByLeague(other);
        assertTrue(rules.isEmpty());
    }

    @Test
    @Order(13)
    void testLeagueRule_twoArgConstructor() {
        LeagueRule r = new LeagueRule(saltyLeague, "Tough rule");
        assertEquals(saltyLeague, r.getLeague());
        assertEquals("Tough rule", r.getRule());
        assertNull(r.getId(), "ID should be null until persisted");
    }

    @Test
    @Order(14)
    void testLeagueRule_allArgsConstructor() {
        LeagueRule r = new LeagueRule(99L, saltyLeague, "Some rule");
        assertEquals(99L, r.getId());
        assertEquals(saltyLeague, r.getLeague());
        assertEquals("Some rule", r.getRule());
    }

    // ---------- PasswordRepository / Password entity ----------

    @Test
    @Order(15)
    void testPassword_persistsViaUser() {
        User u = seedUser("Pass_Word", "pw@x.com");
        // Password persisted via cascade from User
        Optional<Password> p = passwordRepository.findById(u.getId());
        assertTrue(p.isPresent(), "Password row should be created via cascade");
        assertEquals(u.getId(), p.get().getUser().getId(),
                "Password should be linked back to the user via @MapsId");
    }

    @Test
    @Order(16)
    void testPassword_getterSetterRoundTrip() {
        Password p = new Password();
        p.setId(7L);
        p.setPassword("rotated");
        assertEquals(7L, p.getId());
        assertEquals("rotated", p.getPassword());
    }

    @Test
    @Order(17)
    void testTeamMember_existsAfterDelete() {
        // Sanity: delete a TM and existsBy should flip to false
        Optional<TeamMember> tm = teamMemberRepository.findByTeam_IdAndUser_Id(
                masterBatters.getId(), mikeHunt.getId());
        assertTrue(tm.isPresent());
        teamMemberRepository.delete(tm.get());
        teamMemberRepository.flush();

        assertFalse(teamMemberRepository.existsByTeam_IdAndUser_Id(
                masterBatters.getId(), mikeHunt.getId()));
    }

    // --- Helpers ---

    private User seedUser(String username, String email) {
        User u = new User();
        u.setUsername(username);
        u.setEmail(email);
        u.setPermissions(0L);
        Password p = new Password();
        p.setPassword("fart123");
        u.setPassword(p);
        p.setUser(u);
        return userRepository.save(u);
    }

    private League seedLeague(String name, User commissioner) {
        String uniqueName = name + " " + UUID.randomUUID().toString().substring(0, 5);
        League l = new League(uniqueName, commissioner, commissioner, 69420, "TX", true, "Tough Guy Stuff");
        return leagueRepository.save(l);
    }

    private Team seedTeam(String name, League league) {
        Team t = new Team();
        t.setName(name);
        t.setSport("Mud Wrestling");
        t.setLeague(league);
        return teamRepository.save(t);
    }

    private TeamMember seedTeamMember(Team team, User user) {
        TeamMember tm = new TeamMember();
        tm.setTeam(team);
        tm.setUser(user);
        tm.setPermissions(1L);
        return teamMemberRepository.save(tm);
    }
}