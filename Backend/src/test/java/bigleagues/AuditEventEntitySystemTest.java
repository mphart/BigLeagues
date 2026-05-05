package bigleagues;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.dao.DataIntegrityViolationException;

import bigleagues.admin.audit.AuditEvent;
import bigleagues.admin.audit.AuditEventRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Transactional
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@ActiveProfiles("test")
public class AuditEventEntitySystemTest {

    @Autowired
    private AuditEventRepository auditEventRepository;

    @BeforeEach
    void setup() {
        auditEventRepository.deleteAll();
    }

    @Test
    @Order(1)
    void testBuilder_now_setsTimestamp() {
        Instant before = Instant.now().minusSeconds(2);
        AuditEvent ev = AuditEvent.now()
                .action(AuditEvent.Action.LOGIN)
                .outcome(AuditEvent.Outcome.SUCCESS)
                .actorUsername("Hugh_Jass")
                .build();
        Instant after = Instant.now().plusSeconds(2);

        assertNotNull(ev.getTimestamp(), "now() builder should pre-fill timestamp");
        assertTrue(ev.getTimestamp().isAfter(before));
        assertTrue(ev.getTimestamp().isBefore(after));
    }

    @Test
    @Order(2)
    void testBuilder_persistsAllFields() {
        AuditEvent ev = AuditEvent.now()
                .actorId(42L)
                .actorUsername("Anita_Bath")
                .action(AuditEvent.Action.CREATE)
                .resourceType("League")
                .resourceId("13")
                .detail("Created The Salty Spitoon")
                .ipAddress("192.168.1.1")
                .outcome(AuditEvent.Outcome.SUCCESS)
                .build();

        AuditEvent saved = auditEventRepository.saveAndFlush(ev);

        assertNotNull(saved.getId(), "Audit event ID should be generated");
        Optional<AuditEvent> refetched = auditEventRepository.findById(saved.getId());
        assertTrue(refetched.isPresent());
        assertEquals(42L, refetched.get().getActorId());
        assertEquals("Anita_Bath", refetched.get().getActorUsername());
        assertEquals(AuditEvent.Action.CREATE, refetched.get().getAction());
        assertEquals("League", refetched.get().getResourceType());
        assertEquals("13", refetched.get().getResourceId());
        assertEquals("Created The Salty Spitoon", refetched.get().getDetail());
        assertEquals("192.168.1.1", refetched.get().getIpAddress());
        assertEquals(AuditEvent.Outcome.SUCCESS, refetched.get().getOutcome());
    }

    @Test
    @Order(3)
    void testNullActionConstraint() {
        AuditEvent ev = AuditEvent.now()
                .actorUsername("ghost")
                .outcome(AuditEvent.Outcome.SUCCESS)
                .build();
        // action is null

        assertThrows(DataIntegrityViolationException.class,
                () -> auditEventRepository.saveAndFlush(ev),
                "Action is NOT NULL");
    }

    @Test
    @Order(4)
    void testNullOutcomeConstraint() {
        AuditEvent ev = AuditEvent.now()
                .actorUsername("ghost")
                .action(AuditEvent.Action.OTHER)
                .build();
        // outcome is null

        assertThrows(DataIntegrityViolationException.class,
                () -> auditEventRepository.saveAndFlush(ev),
                "Outcome is NOT NULL");
    }

    @Test
    @Order(5)
    void testNullTimestampConstraint() {
        AuditEvent ev = new AuditEvent();
        ev.setAction(AuditEvent.Action.OTHER);
        ev.setOutcome(AuditEvent.Outcome.SUCCESS);
        // timestamp is null

        assertThrows(DataIntegrityViolationException.class,
                () -> auditEventRepository.saveAndFlush(ev),
                "Timestamp is NOT NULL");
    }

    @Test
    @Order(6)
    void testRepository_findAll_returnsAllSaved() {
        auditEventRepository.save(AuditEvent.now()
                .action(AuditEvent.Action.LOGIN)
                .outcome(AuditEvent.Outcome.SUCCESS).build());
        auditEventRepository.save(AuditEvent.now()
                .action(AuditEvent.Action.LOGIN_FAIL)
                .outcome(AuditEvent.Outcome.FAILURE).build());
        auditEventRepository.save(AuditEvent.now()
                .action(AuditEvent.Action.PERMISSION_DENIED)
                .outcome(AuditEvent.Outcome.FAILURE).build());

        List<AuditEvent> events = auditEventRepository.findAll();
        assertEquals(3, events.size());
    }

    @Test
    @Order(7)
    void testActionEnum_valuesPresent() {
        // Sanity: all expected actions are defined
        assertNotNull(AuditEvent.Action.valueOf("LOGIN"));
        assertNotNull(AuditEvent.Action.valueOf("LOGIN_FAIL"));
        assertNotNull(AuditEvent.Action.valueOf("CREATE"));
        assertNotNull(AuditEvent.Action.valueOf("UPDATE"));
        assertNotNull(AuditEvent.Action.valueOf("DELETE"));
        assertNotNull(AuditEvent.Action.valueOf("PERMISSION_DENIED"));
        assertNotNull(AuditEvent.Action.valueOf("DEPLOY"));
        assertNotNull(AuditEvent.Action.valueOf("STREAM_START"));
        assertNotNull(AuditEvent.Action.valueOf("BET_PLACED"));
        assertNotNull(AuditEvent.Action.valueOf("BET_SETTLED"));
        assertNotNull(AuditEvent.Action.valueOf("OTHER"));
    }

    @Test
    @Order(8)
    void testOutcomeEnum_valuesPresent() {
        assertEquals(2, AuditEvent.Outcome.values().length,
                "Outcome enum should have exactly SUCCESS and FAILURE");
    }
}