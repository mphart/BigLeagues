package bigleagues;

import java.time.Instant;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedList;
import java.security.SecureRandom;

public class KeyManager {

  public static class Key {
    static final int ksize = 2048;

    private final short id;
    private final byte[] key;
    private final Instant exp;
    private final Instant iat;

    private Key(Instant exp) {
      SecureRandom rand = new SecureRandom();
      this.key = new byte[ksize];
      rand.nextBytes(this.key);
      this.id = (short) rand.nextInt();
      this.exp = exp;
      this.iat = Instant.now();
    }

    public short getId() {
      return id;
    }

    public byte[] getKey() {
      return key;
    }

    public Instant getExp() {
      return exp;
    }

    public Instant getIat() {
      return iat;
    }
  }

  private static class _KeyManager {
    private final int lifetime;
    private final int max_keys;
    private final int ckInterval;
    private final Deque<Key> keys = new LinkedList<>();

    public _KeyManager(int lifetime, int max_keys) {
      this.lifetime = lifetime;
      this.max_keys = max_keys;
      this.ckInterval = lifetime / max_keys;
    }

    private Key mkKey() {
      Instant now = Instant.now();
      Key key = new Key(now.plusSeconds(this.lifetime));

      while (this.keys.size() >= this.max_keys) {
        this.keys.removeLast();
      }

      this.keys.addFirst(key);
      return key;
    }

    public Key get(short id) {
      Instant now = Instant.now();

      for (Key k : this.keys) {
        if (k.getId() == id) {
          return k.getExp().isAfter(now) ? k : null;
        }
      }

      return null;
    }

    public Key get() {
      Instant now = Instant.now();
      Instant mk = now.minusSeconds(this.ckInterval);

      Key k = this.keys.peekFirst();

      if (k == null) {
        return mkKey();
      }

      return (k.getIat().isBefore(mk) || k.getExp().isBefore(now))
          ? mkKey()
          : k;
    }
  }

  private static final HashMap<String, _KeyManager> store = new HashMap<>();

  private KeyManager() {
  }

  public static Key getKey(String domain, short id) {
    _KeyManager km = store.get(domain);

    return km == null ? null : km.get(id);
  }

  public static Key getKey(String domain) {
    return getKey(domain, 60 * 60, 4);
  }

  public static Key getKey(String domain, int lifespan, int n) {
    _KeyManager km = store.get(domain);

    if (km == null) {
      km = new _KeyManager(lifespan, n);
      store.put(domain, km);
    }

    return km.get();
  }
}
