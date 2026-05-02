package bigleagues;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import bigleagues.users.Password;
import bigleagues.users.User;
import bigleagues.users.UserRepository;
import bigleagues.auth.RefreshTokenRepository;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Transactional 
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@ActiveProfiles("test")
public class UserRepositorySystemTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    private static final String TEST_USERNAME = "Phil_Morbuts";
    private static final String TEST_EMAIL = "phil@itchybutt.com";
    private static final int TEST_ZIP = 69420;

    @BeforeEach
    void setup() {
        refreshTokenRepository.deleteAll();
        userRepository.deleteAll();
        
        seedTestUser(TEST_USERNAME, TEST_EMAIL, TEST_ZIP);
    }

    private void seedTestUser(String username, String email, int zip) {
        User u = new User();
        u.setUsername(username);
        u.setName("Phil Morbuts");
        u.setEmail(email);
        u.setZipcode(zip);
        u.setPermissions(1L);

        Password p = new Password();
        p.setPassword("fart123");
        u.setPassword(p);

        userRepository.save(u);
    }

    @Test
    @Order(1)
    void testFindByUsername() {
        User found = userRepository.findByUsername(TEST_USERNAME);
        assertNotNull(found);
        assertEquals(TEST_EMAIL, found.getEmail());
    }

    @Test
    @Order(2)
    void testFindByEmail() {
        User found = userRepository.findByEmail(TEST_EMAIL);
        assertNotNull(found);
        assertEquals(TEST_USERNAME, found.getUsername());
    }

    @Test
    @Order(3)
    void testExistsByMethods() {
        assertTrue(userRepository.existsByUsername(TEST_USERNAME));
        assertTrue(userRepository.existsByEmail(TEST_EMAIL));
        assertFalse(userRepository.existsByUsername("Seymour_Butts"));
    }

    @Test
    @Order(4)
    void testFindByZipcode() {
        User found = userRepository.findByZipcode(TEST_ZIP);
        assertNotNull(found);
        assertEquals(TEST_USERNAME, found.getUsername());
    }

    @Test
    @Order(5)
    void testDeleteByUsername() {
        assertTrue(userRepository.existsByUsername(TEST_USERNAME));
        
        refreshTokenRepository.deleteAll(); 
        userRepository.deleteByUsername(TEST_USERNAME);
        
        assertFalse(userRepository.existsByUsername(TEST_USERNAME));
    }

    @Test
    @Order(6)
    void testFindByName() {
        User found = userRepository.findByName("Phil Morbuts");
        assertNotNull(found);
        assertEquals(TEST_USERNAME, found.getUsername());
    }
}
