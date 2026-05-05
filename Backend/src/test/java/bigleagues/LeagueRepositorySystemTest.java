package bigleagues;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import bigleagues.leagues.League;
import bigleagues.leagues.LeagueRepository;
import bigleagues.leagues.rules.LeagueRuleRepository;
import bigleagues.leagues.LeagueMemberRepository;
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
public class LeagueRepositorySystemTest {

    @Autowired
    private LeagueRepository leagueRepository;

    @Autowired
    private LeagueRuleRepository leagueRuleRepository;

    @Autowired
    private LeagueMemberRepository leagueMemberRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    private User squidwardJ;
    private User mrKrabsCheap;

    @BeforeEach
    void setup() {
        refreshTokenRepository.deleteAll();
        leagueRuleRepository.deleteAll();
        leagueMemberRepository.deleteAll();
        leagueRepository.deleteAll();
        userRepository.deleteAll();

        squidwardJ = seedUser("Squidward_J", "squidward@krusty.com");
        mrKrabsCheap = seedUser("MrKrabs_Cheap", "krabs@krusty.com");
    }

    @Test
    @Order(1)
    void testSaveAndFindById() {
        League krustyLeague = seedLeague("Krusty Krab Bowling", squidwardJ);
        League saved = leagueRepository.saveAndFlush(krustyLeague);

        assertNotNull(saved.getId(), "League ID should be generated on save");

        Optional<League> found = leagueRepository.findById(saved.getId());
        assertTrue(found.isPresent(), "Should find league by id");
        assertEquals(saved.getName(), found.get().getName());
    }

    @Test
    @Order(2)
    void testFindAll_returnsAllSaved() {
        seedLeague("League A", squidwardJ);
        seedLeague("League B", squidwardJ);
        seedLeague("League C", mrKrabsCheap);

        List<League> all = leagueRepository.findAll();
        assertEquals(3, all.size(), "Should return all 3 saved leagues");
    }

    @Test
    @Order(3)
    void testDeleteById_removesLeague() {
        League toDelete = seedLeague("Doomed League", squidwardJ);
        Long doomedId = toDelete.getId();

        assertTrue(leagueRepository.existsById(doomedId));
        leagueRepository.deleteById(doomedId);
        assertFalse(leagueRepository.existsById(doomedId), "League should be removed after delete");
    }

    @Test
    @Order(4)
    void testUniqueNameConstraint() {
        String uniqueName = "Bikini Bottom Underwater Hockey " + UUID.randomUUID();
        League first = new League(uniqueName, squidwardJ, squidwardJ, 12345, "TX", true, "Hockey");
        leagueRepository.saveAndFlush(first);

        League duplicate = new League(uniqueName, mrKrabsCheap, mrKrabsCheap, 99999, "FL", true, "Hockey");

        assertThrows(Exception.class,
                () -> leagueRepository.saveAndFlush(duplicate),
                "League names should be globally unique");
    }

    @Test
    @Order(5)
    void testToDTO_populatesFields() {
        League krustyLeague = seedLeague("DTO Test League", squidwardJ);
        League saved = leagueRepository.saveAndFlush(krustyLeague);

        var dto = saved.toDTO();
        assertNotNull(dto);
        assertEquals(saved.getId(), dto.id());
        assertEquals(saved.getName(), dto.name());
        assertEquals(squidwardJ.getUsername(), dto.commissionerUsername());
        assertEquals(squidwardJ.getId(), dto.commissionerId());
        assertEquals("TX", dto.state());
    }

    @Test
    @Order(6)
    void testAddMember_addsToList() {
        League krustyLeague = seedLeague("Member Test", squidwardJ);
        League saved = leagueRepository.saveAndFlush(krustyLeague);

        saved.addMember(mrKrabsCheap, 4L);
        leagueRepository.saveAndFlush(saved);

        League refetched = leagueRepository.findById(saved.getId()).orElseThrow();
        assertEquals(1, refetched.getMembers().size(),
                "Member should have been added to the league");
        assertEquals(mrKrabsCheap.getId(), refetched.getMembers().get(0).getUser().getId());
        assertEquals(4L, refetched.getMembers().get(0).getPermissions());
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
}