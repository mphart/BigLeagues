package bigleagues;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.dao.DataIntegrityViolationException;
import jakarta.validation.ConstraintViolationException;

import bigleagues.leagues.League;
import bigleagues.leagues.LeagueRepository;
import bigleagues.leagues.LeagueMember;
import bigleagues.leagues.LeagueDTO;
import bigleagues.users.User;
import bigleagues.users.UserRepository;
import bigleagues.users.Password;
import bigleagues.auth.RefreshTokenRepository;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Transactional
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@ActiveProfiles("test")
public class LeagueEntitySystemTest {

    @Autowired
    private LeagueRepository leagueRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    private User barryMcCockiner;
    private User amandaHugginkiss;

    @BeforeEach
    void setup() {
        // Clearing dependencies to prevent Foreign Key constraint violations
        refreshTokenRepository.deleteAll();
        leagueRepository.deleteAll();
        userRepository.deleteAll();

        barryMcCockiner = seedUser("Barry_McCockiner", "barry@shaft.com");
        amandaHugginkiss = seedUser("Amanda_Hugginkiss", "amanda@kisses.com");
    }

    @Test
    @Order(1)
    void testToDTOConversion() {
        League penIsland = new League(
                "Pen Island All-Stars",
                barryMcCockiner, // Commissioner
                amandaHugginkiss, // Created By
                80085,
                "TX",
                true,
                "Pocket Pool"
        );

        League savedLeague = leagueRepository.saveAndFlush(penIsland);
        LeagueDTO dto = savedLeague.toDTO();

        assertNotNull(dto, "DTO should not be null");
        assertEquals(savedLeague.getId(), dto.id());
        assertEquals("Pen Island All-Stars", dto.name());
        assertEquals("Pocket Pool", dto.sport());
        assertEquals(80085, dto.zipcode());
        assertEquals("TX", dto.state());
        // Verify Commissioner fields explicitly
        assertEquals(barryMcCockiner.getId(), dto.commissionerId());
        assertEquals(barryMcCockiner.getUsername(), dto.commissionerUsername());
    }

    @Test
    @Order(2)
    void testUniqueNameConstraint() {
        League league1 = new League();
        league1.setName("The Salty Spitoon");
        league1.setSport("Tough Guy Stuff");
        leagueRepository.saveAndFlush(league1);

        League league2 = new League();
        league2.setName("The Salty Spitoon"); // Exact same name
        league2.setSport("Weenie Hut Jr");

        assertThrows(DataIntegrityViolationException.class, () -> {
            leagueRepository.saveAndFlush(league2);
        }, "Saving a second league with an identical name should trigger a unique constraint violation");
    }

    @Test
    @Order(3)
    void testBlankNameConstraint() {
        League blankLeague = new League();
        blankLeague.setName("   "); // Fails @NotBlank
        blankLeague.setSport("Thumb Wrestling");

        assertThrows(ConstraintViolationException.class, () -> {
            leagueRepository.saveAndFlush(blankLeague);
        }, "Saving a league with a blank name should trigger a validation exception");
    }

    @Test
    @Order(4)
    void testAddMemberHelperMethod() {
        League league = new League();
        league.setName("Master Debaters");
        league.setSport("Arguing");

        // This is the method you wrote in the Entity
        long adminPermissionBits = 1L;
        league.addMember(amandaHugginkiss, adminPermissionBits);

        League savedLeague = leagueRepository.saveAndFlush(league);

        assertEquals(1, savedLeague.getMembers().size(), "League should have 1 member");

        LeagueMember membership = savedLeague.getMembers().get(0);
        assertEquals(amandaHugginkiss.getId(), membership.getUser().getId(), "The user should match");
        assertEquals(savedLeague.getId(), membership.getLeague().getId(), "The bidirectional league reference should be set");
        assertEquals(adminPermissionBits, membership.getPermissions(), "Permissions should be assigned");
    }

    @Test
    @Order(5)
    void testDefaultValues() {
        League league = new League();
        league.setName("Default League");
        league.setSport("Baseketball");

        League saved = leagueRepository.saveAndFlush(league);

        assertTrue(saved.isIfActive(), "A new league should be active by default");
        assertNotNull(saved.getMembers(), "The members list should be initialized to an empty ArrayList, not null");
        assertEquals(0, saved.getMembers().size());
    }

    // --- Helpers ---

    private User seedUser(String username, String email) {
        User u = new User();
        u.setUsername(username);
        u.setEmail(email);
        u.setPermissions(0L);
        Password p = new Password();
        p.setPassword("securefart123");
        u.setPassword(p);
        p.setUser(u);
        return userRepository.save(u);
    }
}