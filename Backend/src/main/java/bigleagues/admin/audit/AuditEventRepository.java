package bigleagues.admin.audit;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

/**
 * Persistence layer for {@link AuditEvent}.
 *
 * <p>
 * {@link JpaSpecificationExecutor} is included so {@link AuditService} and
 * {@link AuditController} can compose arbitrary filter combinations
 * (actor, action, resource type, outcome, date range) at query time without
 * needing a separate named query for every permutation.
 */
@Repository
public interface AuditEventRepository
    extends JpaRepository<AuditEvent, Long>,
    JpaSpecificationExecutor<AuditEvent> {
}
