package bigleagues.admin.audit;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

/**
 * Persistent record of a security- or data-relevant event.
 *
 * <p>
 * One row is written per meaningful operation: successful writes, all
 * permission denials, authentication attempts, deployments, and bet activity.
 * Read operations are generally not audited unless they involve a permission
 * check failure.
 *
 * <p>
 * Columns are intentionally kept flat (no FK to User) so that audit rows
 * survive user deletion and the table stays cheap to query without joins.
 */
@Entity
@Table(name = "audit_events", indexes = {
    @Index(name = "idx_audit_actor", columnList = "actor_id"),
    @Index(name = "idx_audit_action", columnList = "action"),
    @Index(name = "idx_audit_resource", columnList = "resource_type, resource_id"),
    @Index(name = "idx_audit_ts", columnList = "event_timestamp")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditEvent {
  public enum Action {
    LOGIN, LOGIN_FAIL,
    CREATE, UPDATE, DELETE,
    PERMISSION_DENIED,
    DEPLOY,
    STREAM_START,
    BET_PLACED,
    BET_SETTLED,
    OTHER
  }

  public enum Outcome {
    SUCCESS, FAILURE
  }

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "event_timestamp", nullable = false)
  private Instant timestamp;

  @Column(name = "actor_id")
  private Long actorId;

  @Column(name = "actor_username", length = 128)
  private String actorUsername;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 32)
  private Action action;

  @Column(name = "resource_type", length = 64)
  private String resourceType;

  @Column(name = "resource_id", length = 128)
  private String resourceId;

  @Column(length = 512)
  private String detail;

  @Column(name = "ip_address", length = 64)
  private String ipAddress;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 16)
  private Outcome outcome;

  public static AuditEventBuilder now() {
    return AuditEvent.builder().timestamp(Instant.now());
  }
}
