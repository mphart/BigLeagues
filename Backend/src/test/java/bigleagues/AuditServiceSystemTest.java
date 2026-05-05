package bigleagues;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import bigleagues.admin.audit.AuditEvent;
import bigleagues.admin.audit.AuditEventRepository;
import bigleagues.admin.audit.AuditService;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Transactional
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@ActiveProfiles("test")
public class AuditServiceSystemTest {

    @Autowired
    private AuditService auditService;

    @Autowired
    private AuditEventRepository auditEventRepository;

    @BeforeEach
    void setup() {
        auditEventRepository.deleteAll();
    }

    @Test
    @Order(1)
    void testRecord_persistsEvent() {
        AuditEvent ev = AuditEvent.now()
                .actorId(42L)
                .actorUsername("Hugh_Jass")
                .action(AuditEvent.Action.CREATE)
                .resourceType("League")
                .resourceId("13")
                .detail("Created The Salty Spitoon")
                .outcome(AuditEvent.Outcome.SUCCESS)
                .build();

        auditService.record(ev);

        List<AuditEvent> all = auditEventRepository.findAll();
        assertEquals(1, all.size());
        assertEquals(AuditEvent.Action.CREATE, all.get(0).getAction());
        assertEquals("Hugh_Jass", all.get(0).getActorUsername());
    }

    @Test
    @Order(2)
    void testRecord_resolvesIpWhenMissing() {
        // Outside an HTTP request, resolveIp() returns null — and that's fine
        AuditEvent ev = AuditEvent.now()
                .actorUsername("Anita_Bath")
                .action(AuditEvent.Action.LOGIN)
                .outcome(AuditEvent.Outcome.SUCCESS)
                .build();

        auditService.record(ev);

        AuditEvent stored = auditEventRepository.findAll().get(0);
        // Without servlet context, IP stays null - the call should not throw
        assertNull(stored.getIpAddress(),
                "Outside an HTTP request, IP can't be resolved and should remain null");
    }

    @Test
    @Order(3)
    void testRecord_preservesPreSetIp() {
        AuditEvent ev = AuditEvent.now()
                .actorUsername("Ben_Dover")
                .action(AuditEvent.Action.OTHER)
                .ipAddress("10.0.0.42")
                .outcome(AuditEvent.Outcome.SUCCESS)
                .build();

        auditService.record(ev);

        AuditEvent stored = auditEventRepository.findAll().get(0);
        assertEquals("10.0.0.42", stored.getIpAddress(),
                "Pre-set IP must not be overwritten");
    }

    @Test
    @Order(4)
    void testRecordAnonymous_buildsFailureEvent() {
        auditService.recordAnonymous(
                AuditEvent.Action.LOGIN_FAIL,
                "User",
                "Bad password attempt for unknown user",
                AuditEvent.Outcome.FAILURE);

        List<AuditEvent> all = auditEventRepository.findAll();
        assertEquals(1, all.size());
        AuditEvent ev = all.get(0);
        assertEquals(AuditEvent.Action.LOGIN_FAIL, ev.getAction());
        assertEquals(AuditEvent.Outcome.FAILURE, ev.getOutcome());
        assertEquals("anonymous", ev.getActorUsername());
        assertNull(ev.getActorId(), "Anonymous events must not have an actor id");
        assertEquals("User", ev.getResourceType());
        assertEquals("Bad password attempt for unknown user", ev.getDetail());
    }

    @Test
    @Order(5)
    void testRecord_failureSwallowed_neverPropagates() {
        // Force a failure path: AuditEvent with no action / outcome will fail at
        // persistence layer due to NOT NULL constraints, but the service must NOT throw.
        AuditEvent broken = AuditEvent.now().actorUsername("ghost").build();
        // action and outcome are null

        assertDoesNotThrow(() -> auditService.record(broken),
                "Audit failures must NEVER propagate to the caller");
    }

    @Test
    @Order(6)
    void testRecord_multipleEventsAccumulate() {
        for (int i = 0; i < 5; i++) {
            auditService.record(AuditEvent.now()
                    .actorUsername("user_" + i)
                    .action(AuditEvent.Action.OTHER)
                    .outcome(AuditEvent.Outcome.SUCCESS)
                    .build());
        }
        assertEquals(5, auditEventRepository.findAll().size());
    }
}