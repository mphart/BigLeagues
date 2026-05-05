package bigleagues;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import bigleagues.leagues.League;
import bigleagues.leagues.LeagueMember;
import bigleagues.leagues.LeagueMemberRepository;
import bigleagues.leagues.LeagueRepository;
import bigleagues.leagues.rules.LeagueRuleRepository;
import bigleagues.users.User;
import bigleagues.users.UserRepository;
import bigleagues.users.Password;
import bigleagues.auth.RefreshTokenRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Transactional
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@ActiveProfiles("test")
public class LeagueMemberRepositorySystemTest {

    @Autowired
    private LeagueMemberRepository leagueMemberRepository;

    @Autowired
    private LeagueRepository leagueRepository;

    @Autowired
    private LeagueRuleRepository leagueRuleRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    private User sandyCheex;
    private User larryLobster;
    private User pearlKrabs;
    private League karateLeague;
    private League surfLeague;

    @BeforeEach
    void setup() {
        refreshTokenRepository.deleteAll();
        leagueRuleRepository.deleteAll();
        leagueMemberRepository.deleteAll();
        leagueRepository.deleteAll();
        userRepository.deleteAll();

        sandyCheex = seedUser("Sandy_Cheex", "sandy@treedome.com");
        larryLobster = seedUser("Larry_Lobster", "larry@gym.com");
        pearlKrabs = seedUser("Pearl_Krabs", "pearl@whale.com");

        karateLeague = seedLeague("Texas Karate", sandyCheex);
        surfLeague = seedLeague("Goo Lagoon Surf", larryLobster);

        // Sandy member of both leagues
        seedMember(karateLeague, sandyCheex, 64L);
        seedMember(surfLeague, sandyCheex, 16L);
        // Larry only in surf
        seedMember(surfLeague, larryLobster, 64L);
        // Pearl is not in any league
    }

    @Test
    @Order(1)
    void testFindAllLeaguesByUserId_returnsBoth() {
        List<League> sandysLeagues = leagueMemberRepository.findAllLeaguesByUserId(sandyCheex.getId());
        assertEquals(2, sandysLeagues.size(),
                "Sandy should be in 2 leagues");
    }

    @Test
    @Order(2)
    void testFindAllLeaguesByUserId_singleLeague() {
        List<League> larrysLeagues = leagueMemberRepository.findAllLeaguesByUserId(larryLobster.getId());
        assertEquals(1, larrysLeagues.size(), "Larry should be in only 1 league");
        assertEquals(surfLeague.getId(), larrysLeagues.get(0).getId());
    }

    @Test
    @Order(3)
    void testFindAllLeaguesByUserId_noLeagues() {
        List<League> pearlsLeagues = leagueMemberRepository.findAllLeaguesByUserId(pearlKrabs.getId());
        assertTrue(pearlsLeagues.isEmpty(), "Pearl is not a member of any league");
    }

    @Test
    @Order(4)
    void testExistsByLeagueAndUser_true() {
        boolean exists = leagueMemberRepository.existsByLeague_Id_AndUser_Id(
                karateLeague.getId(), sandyCheex.getId());
        assertTrue(exists, "Sandy is a member of the karate league");
    }

    @Test
    @Order(5)
    void testExistsByLeagueAndUser_false() {
        boolean exists = leagueMemberRepository.existsByLeague_Id_AndUser_Id(
                karateLeague.getId(), pearlKrabs.getId());
        assertFalse(exists, "Pearl is NOT a member of the karate league");
    }

    @Test
    @Order(6)
    void testFindByLeagueAndUser_present() {
        Optional<LeagueMember> sandyKarate = leagueMemberRepository.findByLeague_IdAndUser_Id(
                karateLeague.getId(), sandyCheex.getId());

        assertTrue(sandyKarate.isPresent(), "Sandy's karate membership should be findable");
        assertEquals(64L, sandyKarate.get().getPermissions(),
                "Permission bits should match what was seeded");
    }

    @Test
    @Order(7)
    void testFindByLeagueAndUser_absent() {
        Optional<LeagueMember> ghostMembership = leagueMemberRepository.findByLeague_IdAndUser_Id(
                surfLeague.getId(), pearlKrabs.getId());
        assertTrue(ghostMembership.isEmpty(),
                "Pearl has no membership row in any league");
    }

    @Test
    @Order(8)
    void testFindByLeagueAndUser_differentLeague() {
        // Sandy IS in surfLeague but with different permissions than karate
        Optional<LeagueMember> sandySurf = leagueMemberRepository.findByLeague_IdAndUser_Id(
                surfLeague.getId(), sandyCheex.getId());
        assertTrue(sandySurf.isPresent());
        assertEquals(16L, sandySurf.get().getPermissions(),
                "Permission for the surf league should be 16, not 64");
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

    private LeagueMember seedMember(League league, User user, Long perms) {
        LeagueMember lm = new LeagueMember();
        lm.setLeague(league);
        lm.setUser(user);
        lm.setPermissions(perms);
        return leagueMemberRepository.save(lm);
    }
}