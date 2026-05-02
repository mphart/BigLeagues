package bigleagues;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.dao.DataIntegrityViolationException;

import bigleagues.teams.Team;
import bigleagues.teams.TeamRepository;
import bigleagues.teams.TeamMember;
import bigleagues.teams.TeamMemberRepository;
import bigleagues.teams.TeamMemberResponseDTO;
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
public class TeamMemberEntitySystemTest {
    @Autowired
    private TeamMemberRepository teamMemberRepository;

    @Autowired
    private TeamRepository teamRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    private User dixieNormous;
    private Team couchPotatoes;

    @BeforeEach
    void setup() {
        refreshTokenRepository.deleteAll();
        teamMemberRepository.deleteAll();
        teamRepository.deleteAll();
        userRepository.deleteAll();

        dixieNormous = seedUser("Dixie_Normous", "dixie@huge.com");
        couchPotatoes = seedTeam("The Couch Potatoes");
    }

    @Test
    @Order(1)
    void testToDTOConversion() {
        TeamMember member = new TeamMember();
        member.setUser(dixieNormous);
        member.setTeam(couchPotatoes);
        member.setPermissions(5L); // Arbitrary permission bitmask

        TeamMember savedMember = teamMemberRepository.save(member);

        TeamMemberResponseDTO dto = savedMember.toDTO();

        assertNotNull(dto, "DTO should not be null");
        assertEquals(dixieNormous.getId(), dto.userId(), "DTO User ID should match the entity");
        assertEquals(dixieNormous.getUsername(), dto.username(), "DTO Username should match the entity");
        assertEquals(5L, dto.permissions(), "DTO Permissions should match the entity");
    }

    @Test
    @Order(2)
    void testNullTeamConstraint() {
        TeamMember orphanedMember = new TeamMember();
        orphanedMember.setUser(dixieNormous);
        orphanedMember.setPermissions(1L);

        assertThrows(DataIntegrityViolationException.class, () -> {
            teamMemberRepository.saveAndFlush(orphanedMember);
        }, "Saving a TeamMember without a Team should trigger a database constraint violation");
    }

    @Test
    @Order(3)
    void testNullUserConstraint() {
        TeamMember ghostMember = new TeamMember();
        ghostMember.setTeam(couchPotatoes);
        ghostMember.setPermissions(1L);

        assertThrows(DataIntegrityViolationException.class, () -> {
            teamMemberRepository.saveAndFlush(ghostMember);
        }, "Saving a TeamMember without a User should trigger a database constraint violation");
    }

    @Test
    @Order(4)
    void testNullPermissionsConstraint() {
        TeamMember cluelessMember = new TeamMember();
        cluelessMember.setUser(dixieNormous);
        cluelessMember.setTeam(couchPotatoes);

        assertThrows(DataIntegrityViolationException.class, () -> {
            teamMemberRepository.saveAndFlush(cluelessMember);
        }, "Saving a TeamMember without permissions should trigger a database constraint violation");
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
        t.setSport("Mud Wrestling");
        return teamRepository.save(t);
    }
}
