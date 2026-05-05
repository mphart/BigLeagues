package bigleagues;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.jpa.domain.Specification;

import bigleagues.admin.audit.AuditEvent;
import bigleagues.admin.audit.AuditEventRepository;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Transactional
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@ActiveProfiles("test")
public class AuditEventRepositorySystemTest {

    @Autowired
    private AuditEventRepository auditEventRepository;

    @BeforeEach
    void setup() {
        auditEventRepository.deleteAll();
        seedAuditLogs();
    }

    private void seedAuditLogs() {
        AuditEvent log1 = AuditEvent.now()
            .actorUsername("Hugh_Jass")
            .action(AuditEvent.Action.LOGIN)
            .outcome(AuditEvent.Outcome.SUCCESS)
            .ipAddress("192.168.1.1")
            .build();
        log1.setTimestamp(Instant.now().minus(1, ChronoUnit.HOURS)); 

        AuditEvent log2 = AuditEvent.now()
            .actorUsername("Seymour_Butts")
            .action(AuditEvent.Action.LOGIN_FAIL)
            .outcome(AuditEvent.Outcome.FAILURE)
            .ipAddress("10.0.0.5")
            .build();

        AuditEvent log3 = AuditEvent.now()
            .actorUsername("Hugh_Jass")
            .action(AuditEvent.Action.PERMISSION_DENIED)
            .resourceType("League")
            .outcome(AuditEvent.Outcome.FAILURE)
            .build();

        auditEventRepository.saveAllAndFlush(List.of(log1, log2, log3));
    }

    @Test
    @Order(1)
    void testBasicRetrieval() {
        assertEquals(3, auditEventRepository.count(), "Should have seeded exactly 3 audit logs");
    }

    @Test
    @Order(2)
    void testJpaSpecification_FilterByActor() {
        Specification<AuditEvent> isHughJass = (root, query, criteriaBuilder) -> 
            criteriaBuilder.equal(root.get("actorUsername"), "Hugh_Jass");

        List<AuditEvent> results = auditEventRepository.findAll(isHughJass);

        assertEquals(2, results.size(), "Hugh Jass should have exactly 2 audit logs");
    }

    @Test
    @Order(3)
    void testJpaSpecification_FilterByActionAndOutcome() {
        Specification<AuditEvent> isFailure = (root, query, criteriaBuilder) -> 
            criteriaBuilder.equal(root.get("outcome"), AuditEvent.Outcome.FAILURE);

        Specification<AuditEvent> isLoginFail = (root, query, criteriaBuilder) -> 
            criteriaBuilder.equal(root.get("action"), AuditEvent.Action.LOGIN_FAIL);

        List<AuditEvent> results = auditEventRepository.findAll(isFailure.and(isLoginFail));

        assertEquals(1, results.size(), "Should find exactly 1 failed login event");
        assertEquals("Seymour_Butts", results.get(0).getActorUsername());
    }

    @Test
    @Order(4)
    void testJpaSpecification_FilterByDateRange() {
        Instant thirtyMinutesAgo = Instant.now().minus(30, ChronoUnit.MINUTES);

        Specification<AuditEvent> isRecent = (root, query, criteriaBuilder) -> 
            criteriaBuilder.greaterThanOrEqualTo(root.get("timestamp"), thirtyMinutesAgo);

        List<AuditEvent> results = auditEventRepository.findAll(isRecent);

        assertEquals(2, results.size(), "Should only find the 2 recent logs");
        assertTrue(results.stream().noneMatch(log -> log.getAction() == AuditEvent.Action.LOGIN));
    }
}
