package bigleagues.admin.keys;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;

@Service
public class KeyService {

  private static final int KEY_SIZE_BYTES = 32;
  private static final int DEFAULT_LIFESPAN_SEC = 60 * 60;
  private static final int MAX_KEYS_PER_DOMAIN = 4;
  private static final int ROTATION_INTERVAL_SEC = DEFAULT_LIFESPAN_SEC / MAX_KEYS_PER_DOMAIN;

  @Autowired
  private KeyRepository keyRepo;

  public KeyEntity getKey(String domain, String keyHash) {
    Optional<KeyEntity> keyOpt = keyRepo.findByDomainAndKeyId(domain, keyHash);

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

  public synchronized KeyEntity forceRotateKey(String domain) {
    // By bypassing the rotation time check, this forces a new key
    return generateAndSaveKey(domain);
  }

  private synchronized KeyEntity generateAndSaveKey(String domain) {
    SecureRandom rand = new SecureRandom();
    byte[] keyBytes = new byte[KEY_SIZE_BYTES];
    rand.nextBytes(keyBytes);

    // --- NEW HASH LOGIC ---
    String keyHash;
    try {
      MessageDigest digest = MessageDigest.getInstance("SHA-256");
      byte[] hashBytes = digest.digest(keyBytes);
      keyHash = Base64.getUrlEncoder().withoutPadding().encodeToString(hashBytes);
    } catch (Exception e) {
      throw new RuntimeException("Failed to generate SHA-256 key hash", e);
    }

    Instant now = Instant.now();
    Instant exp = now.plusSeconds(DEFAULT_LIFESPAN_SEC);

    KeyEntity newKey = new KeyEntity(domain, keyHash, keyBytes, now, exp);
    return keyRepo.save(newKey);
  }

  @org.springframework.transaction.annotation.Transactional
  public int cleanupExpiredKeys() {
    Instant now = Instant.now();
    int count = keyRepo.countByExpBefore(now);
    keyRepo.deleteByExpBefore(now);
    return count;
  }
}
