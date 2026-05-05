package bigleagues;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import jakarta.validation.ConstraintViolationException;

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
public class UserEntitySystemTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @BeforeEach
    void cleanup() {
        refreshTokenRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    @Order(1)
    void testUserBidirectionalPasswordMapping() {
        User phil = new User();
        phil.setUsername("Phil_Morbuts");
        phil.setEmail("phil@itchybutt.com");

        Password p = new Password();
        p.setPassword("fart123");

        // This triggers your custom setPassword logic
        phil.setPassword(p);

        User savedPhil = userRepository.save(phil);

        assertNotNull(savedPhil.getId());
        assertNotNull(savedPhil.getPassword());
        assertEquals(savedPhil, savedPhil.getPassword().getUser(), "Password should point back to the user");
    }

    @Test
    @Order(2)
    void testInvalidEmailConstraint() {
        User badPhil = new User();
        badPhil.setUsername("Smelly_Phil");
        badPhil.setEmail("not-an-email"); // Should fail regex

        // Validation usually triggers during the flush to the DB
        assertThrows(ConstraintViolationException.class, () -> {
            userRepository.saveAndFlush(badPhil);
        });
    }

    @Test
    @Order(3)
    void testBlankUsernameConstraint() {
        User ghostPhil = new User();
        ghostPhil.setUsername(""); // Should fail @NotBlank
        ghostPhil.setEmail("ghost@butt.com");

        assertThrows(ConstraintViolationException.class, () -> {
            userRepository.saveAndFlush(ghostPhil);
        });
    }

    @Test
    @Order(4)
    void testOrphanRemoval() {
        User phil = new User();
        phil.setUsername("Phil_Morbuts");
        phil.setEmail("phil@itchybutt.com");
        Password p = new Password();
        p.setPassword("fart123");
        phil.setPassword(p);

        User savedPhil = userRepository.saveAndFlush(phil);

        savedPhil.setPassword(null);
        userRepository.saveAndFlush(savedPhil);

        User updatedPhil = userRepository.findById(savedPhil.getId()).orElseThrow();
        assertNull(updatedPhil.getPassword(), "Password record should be deleted from DB");
    }

    @Test
    @Order(5)
    void testDefaultValues() {
        User freshPhil = new User();
        freshPhil.setUsername("Fresh_Phil");
        freshPhil.setEmail("fresh@butt.com");

        User saved = userRepository.saveAndFlush(freshPhil);

        assertTrue(saved.isIfActive(), "User should be active by default");
        assertEquals(0L, saved.getPermissions(), "Permissions should default to 0L");
    }
}