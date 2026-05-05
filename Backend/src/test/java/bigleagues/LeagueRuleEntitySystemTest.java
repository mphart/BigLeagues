package bigleagues;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import bigleagues.leagues.rules.LeagueRule;
import bigleagues.leagues.rules.LeagueRuleRepository;
import bigleagues.leagues.League;
import bigleagues.leagues.LeagueRepository;
import bigleagues.users.User;
import bigleagues.users.UserRepository;
import bigleagues.users.Password;
import bigleagues.auth.RefreshTokenRepository;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Transactional
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@ActiveProfiles("test")
public class LeagueRuleEntitySystemTest {

    @Autowired
    private LeagueRuleRepository leagueRuleRepository;

    @Autowired
    private LeagueRepository leagueRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    private User mikeOck;
    private League saltySpitoon;

    @BeforeEach
    void setup() {
        // Delete children before parents to avoid foreign key violations
        refreshTokenRepository.deleteAll();
        leagueRuleRepository.deleteAll();
        leagueRepository.deleteAll();
        userRepository.deleteAll();

        mikeOck = seedUser("Mike_Ock", "mike@ock.com");
        saltySpitoon = seedLeague("The Salty Spitoon", mikeOck);
    }

    @Test
    @Order(1)
    void testToDTOConversion() {
        LeagueRule rule = new LeagueRule(saltySpitoon, "No Weenies Allowed");
        LeagueRule savedRule = leagueRuleRepository.saveAndFlush(rule);

        LeagueRule.LeagueRuleDTO dto = savedRule.toDTO();

        assertNotNull(dto, "DTO should not be null");
        assertEquals(savedRule.getId(), dto.id());
        assertEquals(saltySpitoon.getId(), dto.leagueId());
        assertEquals("No Weenies Allowed", dto.rule());
    }

    @Test
    @Order(2)
    void testSaveAndRetrieveRule() {
        LeagueRule rule1 = new LeagueRule(saltySpitoon, "First rule of Salty Spitoon: You do not talk about Salty Spitoon");
        LeagueRule rule2 = new LeagueRule(saltySpitoon, "Must eat a bowl of nails for breakfast without milk");

        leagueRuleRepository.saveAll(List.of(rule1, rule2));
        leagueRuleRepository.flush();

        List<LeagueRule> allRules = leagueRuleRepository.findAll();

        assertEquals(2, allRules.size(), "Should have saved exactly 2 rules");
        assertTrue(allRules.stream().anyMatch(r -> r.getRule().contains("bowl of nails")), "The specific rule text should persist");
    }

    @Test
    @Order(3)
    void testEntityConstructor() {
        LeagueRule rule = new LeagueRule(saltySpitoon, "Only crying allowed on Thursdays");

        assertEquals(saltySpitoon, rule.getLeague());
        assertEquals("Only crying allowed on Thursdays", rule.getRule());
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
        p.setUser(u); // Bidirectional mapping
        return userRepository.save(u);
    }

    private League seedLeague(String name, User commissioner) {
        // The Fix: Appending a random UUID prevents cross-test unique constraint collisions
        String uniqueName = name + " " + java.util.UUID.randomUUID().toString().substring(0, 5);

        League l = new League(
                uniqueName,
                commissioner,
                commissioner,
                69420,
                "TX",
                true,
                "Tough Guy Stuff"
        );
        return leagueRepository.save(l);
    }
}