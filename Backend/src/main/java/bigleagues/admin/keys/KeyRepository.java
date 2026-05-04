package bigleagues.admin.keys;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface KeyRepository extends JpaRepository<KeyEntity, Long> {
  Optional<KeyEntity> findByDomainAndKeyId(String domain, Short keyId);

  @Query("SELECT k FROM KeyEntity k WHERE k.domain = :domain ORDER BY k.iat DESC LIMIT 1")
  Optional<KeyEntity> findLatestByDomain(String domain);

  void deleteByExpBefore(java.time.Instant time);
}
