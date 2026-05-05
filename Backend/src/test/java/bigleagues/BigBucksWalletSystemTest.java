package bigleagues;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.dao.DataIntegrityViolationException;

import bigleagues.betting.BigBucksWallet;
import bigleagues.betting.BigBucksWalletRepository;
import bigleagues.users.User;
import bigleagues.users.UserRepository;
import bigleagues.users.Password;
import bigleagues.auth.RefreshTokenRepository;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Transactional
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@ActiveProfiles("test")
public class BigBucksWalletSystemTest {

    @Autowired
    private BigBucksWalletRepository walletRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    private User aPocalypse;
    private User bigBucksGoofy;

    @BeforeEach
    void setup() {
        refreshTokenRepository.deleteAll();
        walletRepository.deleteAll();
        userRepository.deleteAll();

        aPocalypse = seedUser("A_Pocalypse", "apoc@end.com");
        bigBucksGoofy = seedUser("BigBucks_Goofy", "goofy@cha.com");
    }

    @Test
    @Order(1)
    void testConstructor_setsDefaultBalance() {
        BigBucksWallet wallet = new BigBucksWallet(aPocalypse);

        assertEquals(aPocalypse, wallet.getUser(), "User should be set");
        assertEquals(BigBucksWallet.DEFAULT_BALANCE, wallet.getBalance(),
                "New wallet should start at the default balance");
        assertEquals(new BigDecimal("1000.00"), wallet.getBalance(),
                "Default starting balance should be 1000.00 BigBucks");
    }

    @Test
    @Order(2)
    void testWalletPersists() {
        BigBucksWallet wallet = new BigBucksWallet(aPocalypse);
        BigBucksWallet saved = walletRepository.saveAndFlush(wallet);

        assertNotNull(saved.getId(), "Wallet ID should be generated on save");
        assertEquals(aPocalypse.getId(), saved.getUser().getId());
        assertEquals(BigBucksWallet.DEFAULT_BALANCE, saved.getBalance());
    }

    @Test
    @Order(3)
    void testFindByUser_Id_present() {
        BigBucksWallet wallet = new BigBucksWallet(bigBucksGoofy);
        walletRepository.saveAndFlush(wallet);

        Optional<BigBucksWallet> found = walletRepository.findByUser_Id(bigBucksGoofy.getId());
        assertTrue(found.isPresent(), "Wallet should be findable by user id");
        assertEquals(BigBucksWallet.DEFAULT_BALANCE, found.get().getBalance());
    }

    @Test
    @Order(4)
    void testFindByUser_Id_absent() {
        Optional<BigBucksWallet> found = walletRepository.findByUser_Id(99999999L);
        assertTrue(found.isEmpty(), "Non-existent user id should yield empty optional");
    }

    @Test
    @Order(5)
    void testWalletBalance_canBeMutated() {
        BigBucksWallet wallet = new BigBucksWallet(aPocalypse);
        BigBucksWallet saved = walletRepository.saveAndFlush(wallet);

        // Top-up
        saved.setBalance(saved.getBalance().add(new BigDecimal("250.00")));
        walletRepository.saveAndFlush(saved);

        BigBucksWallet refetched = walletRepository.findById(saved.getId()).orElseThrow();
        assertEquals(new BigDecimal("1250.00"), refetched.getBalance(),
                "Balance should reflect top-up");
    }

    @Test
    @Order(6)
    void testWalletBalance_canBeDeducted() {
        BigBucksWallet wallet = new BigBucksWallet(aPocalypse);
        BigBucksWallet saved = walletRepository.saveAndFlush(wallet);

        saved.setBalance(saved.getBalance().subtract(new BigDecimal("400.00")));
        walletRepository.saveAndFlush(saved);

        BigBucksWallet refetched = walletRepository.findById(saved.getId()).orElseThrow();
        assertEquals(new BigDecimal("600.00"), refetched.getBalance(),
                "Balance should reflect bet deduction");
    }

    @Test
    @Order(7)
    void testNullUserConstraint() {
        BigBucksWallet ghost = new BigBucksWallet();
        ghost.setBalance(new BigDecimal("500.00"));
        // user is intentionally null

        assertThrows(DataIntegrityViolationException.class,
                () -> walletRepository.saveAndFlush(ghost),
                "Wallet without a user should violate FK constraint");
    }

    @Test
    @Order(8)
    void testNullBalanceConstraint() {
        BigBucksWallet broke = new BigBucksWallet();
        broke.setUser(aPocalypse);
        // balance is intentionally null

        assertThrows(DataIntegrityViolationException.class,
                () -> walletRepository.saveAndFlush(broke),
                "Wallet without a balance should violate NOT NULL constraint");
    }

    @Test
    @Order(9)
    void testOneWalletPerUserConstraint() {
        BigBucksWallet first = new BigBucksWallet(aPocalypse);
        walletRepository.saveAndFlush(first);

        BigBucksWallet duplicate = new BigBucksWallet(aPocalypse);
        assertThrows(DataIntegrityViolationException.class,
                () -> walletRepository.saveAndFlush(duplicate),
                "user_id has a UNIQUE constraint - only one wallet per user");
    }

    @Test
    @Order(10)
    void testNoArgsConstructor_leavesFieldsNull() {
        BigBucksWallet empty = new BigBucksWallet();
        assertNull(empty.getId());
        assertNull(empty.getUser());
        assertNull(empty.getBalance());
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
}