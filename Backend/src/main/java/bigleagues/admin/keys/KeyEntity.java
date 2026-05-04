package bigleagues.admin.keys;

import jakarta.persistence.*;
import lombok.Getter;

import java.time.Instant;

@Entity
@Table(name = "jwt_keys")
@Getter
public class KeyEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false)
  private String domain;

  @Column(nullable = false, name = "key_id")
  private Short keyId;

  @Column(nullable = false, name = "secret_key", length = 32)
  private byte[] key;

  @Column(nullable = false)
  private Instant iat;

  @Column(nullable = false)
  private Instant exp;

  public KeyEntity() {
  }

  public KeyEntity(String domain, Short keyId, byte[] key, Instant iat, Instant exp) {
    this.domain = domain;
    this.keyId = keyId;
    this.key = key;
    this.iat = iat;
    this.exp = exp;
  }
}
