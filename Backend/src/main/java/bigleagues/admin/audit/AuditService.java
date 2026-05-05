package bigleagues.admin.audit;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Application-level service for persisting {@link AuditEvent} records.
 *
 * <h3>Usage in controllers</h3>
 * 
 * <pre>{@code
 * auditService.record(AuditEvent.now()
 *     .actorId(user.getId())
 *     .actorUsername(user.getUsername())
 *     .action(AuditEvent.Action.CREATE)
 *     .resourceType("League")
 *     .resourceId(String.valueOf(league.getId()))
 *     .detail("name=" + league.getName())
 *     .outcome(AuditEvent.Outcome.SUCCESS)
 *     .build());
 * }</pre>
 *
 * <h3>Thread safety</h3>
 * {@link #record} is marked {@code @Async} so it never adds latency to the
 * HTTP response path. Enable async in your Spring Boot application class:
 * 
 * <pre>{@code @EnableAsync}</pre>
 *
 * <h3>Failure handling</h3>
 * A DB write failure is logged at ERROR level but never propagated — audit
 * persistence must never cause a user-visible error.
 */
@Service
public class AuditService {

  private static final Logger log = LoggerFactory.getLogger(AuditService.class);

  private final AuditEventRepository repository;

  public AuditService(AuditEventRepository repository) {
    this.repository = repository;
  }

  /**
   * Persists an {@link AuditEvent} asynchronously.
   *
   * <p>
   * The IP address is automatically resolved from the current HTTP request
   * context if not already set on the event. If the current thread has no
   * servlet request context (e.g. in a background thread) the IP is left null.
   *
   * @param event a fully-built {@link AuditEvent}; timestamp must be set
   *              (use {@link AuditEvent#now()} to get a builder pre-seeded with
   *              the current time)
   */
  @Async
  public void record(AuditEvent event) {
    try {
      // Auto-fill IP if caller didn't set it.
      if (event.getIpAddress() == null) {
        event.setIpAddress(resolveIp());
      }
      repository.save(event);
    } catch (Exception e) {
      // Audit failure must never surface to the caller.
      log.error("Failed to persist audit event [action={}, actor={}, resource={}/{}]: {}",
          event.getAction(), event.getActorUsername(),
          event.getResourceType(), event.getResourceId(),
          e.getMessage(), e);
    }
  }

  /**
   * Convenience overload for unauthenticated failure events (e.g. failed login
   * attempts where no user ID is known yet).
   */
  @Async
  public void recordAnonymous(AuditEvent.Action action,
      String resourceType, String detail, AuditEvent.Outcome outcome) {
    record(AuditEvent.now()
        .actorId(null)
        .actorUsername("anonymous")
        .action(action)
        .resourceType(resourceType)
        .resourceId(null)
        .detail(detail)
        .outcome(outcome)
        .build());
  }

  private String resolveIp() {
    try {
      ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
      if (attrs == null)
        return null;

      HttpServletRequest req = attrs.getRequest();
      String forwarded = req.getHeader("X-Forwarded-For");
      if (forwarded != null && !forwarded.isBlank()) {
        return forwarded.split(",")[0].trim();
      }
      return req.getRemoteAddr();
    } catch (Exception e) {
      return null;
    }
  }
}
