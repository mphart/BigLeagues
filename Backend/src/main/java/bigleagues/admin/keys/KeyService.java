package bigleagues.admin.keys;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Optional;

@Service
public class KeyService {

  private static final int KEY_SIZE_BYTES = 32; // 256 bits for HS256
  private static final int DEFAULT_LIFESPAN_SEC = 60 * 60; // 1 hour
  private static final int MAX_KEYS_PER_DOMAIN = 4;
  private static final int ROTATION_INTERVAL_SEC = DEFAULT_LIFESPAN_SEC / MAX_KEYS_PER_DOMAIN;

  @Autowired
  private KeyRepository keyRepo;

  public KeyEntity getKey(String domain, short keyId) {
    Optional<KeyEntity> keyOpt = keyRepo.findByDomainAndKeyId(domain, keyId);

    if (keyOpt.isPresent()) {
      KeyEntity key = keyOpt.get();
      if (key.getExp().isAfter(Instant.now())) {
        return key;
      }
    }
    return null;
  }

  public KeyEntity getActiveKey(String domain) {
    Optional<KeyEntity> latestOpt = keyRepo.findLatestByDomain(domain);
    Instant now = Instant.now();

    if (latestOpt.isPresent()) {
      KeyEntity latest = latestOpt.get();
      Instant rotationTime = latest.getIat().plusSeconds(ROTATION_INTERVAL_SEC);

      if (now.isBefore(rotationTime) && now.isBefore(latest.getExp())) {
        return latest;
      }
    }

    return generateAndSaveKey(domain);
  }

  private synchronized KeyEntity generateAndSaveKey(String domain) {
    Optional<KeyEntity> latestOpt = keyRepo.findLatestByDomain(domain);
    Instant now = Instant.now();
    if (latestOpt.isPresent()) {
      KeyEntity latest = latestOpt.get();
      if (now.isBefore(latest.getIat().plusSeconds(ROTATION_INTERVAL_SEC))) {
        return latest;
      }
    }

    SecureRandom rand = new SecureRandom();
    byte[] keyBytes = new byte[KEY_SIZE_BYTES];
    rand.nextBytes(keyBytes);
    short keyId = (short) rand.nextInt();

    Instant exp = now.plusSeconds(DEFAULT_LIFESPAN_SEC);

    KeyEntity newKey = new KeyEntity(domain, keyId, keyBytes, now, exp);
    return keyRepo.save(newKey);
  }
}
