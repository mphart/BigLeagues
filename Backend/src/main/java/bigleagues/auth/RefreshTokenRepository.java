package bigleagues.auth;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface RefreshTokenRepository extends JpaRepository<RefreshTokenEntity, Long> {
  RefreshTokenEntity findByToken(String token);

  void deleteByToken(String token);
}
