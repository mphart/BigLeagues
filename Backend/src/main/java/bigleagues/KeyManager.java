package bigleagues;

import java.time.Instant;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.Queue;
import java.util.Random;

public class KeyManager {
  public class Key {
    static final int ksize = 2048;
    private short id;
    byte[] key;
    Instant ex;
    Instant mt;

    private Key(Instant ex) {
      Random rand = new Random();
      this.key = new byte[Key.ksize];
      rand.nextBytes(this.key);
      this.id = ((short) rand.nextInt());
      this.ex = ex;
      this.mt = Instant.now();
    }
  };

  private class _KeyManager {
    private int lifetime;
    private int max_keys;
    private int _ck_int;
    private Queue<Key> keys;

    public _KeyManager(int lifetime, int max_keys) {
      this.lifetime = lifetime;
      this.max_keys = max_keys;
      this._ck_int = lifetime / max_keys;

      keys = new LinkedList<Key>();
    }

    private Key _mk_key() {
      Instant now = Instant.now();
      Key key = new Key(now.plusSeconds(this.lifetime));

      while (this.keys.size() >= this.max_keys)
        this.keys.poll();

      this.keys.add(key);

      return key;
    }

    public Key get(short id) {
      Instant now = Instant.now();

      for (Key k : this.keys) {
        if (k.id == id) {
          return k.ex.isBefore(now) ? k : null;
        }
      }

      return null;
    }

    public Key get() {
      Instant now = Instant.now();
      Instant mk = Instant.now().minusSeconds(this._ck_int);

      Key k = this.keys.peek();

      return k.mt.isBefore(mk) || k.ex.isBefore(now) ? this._mk_key() : k;

    }
  };

  private static HashMap<Integer, _KeyManager> store = new HashMap<>();

  private KeyManager() {
  }

  public static Key getKey(String id) {

  }

};
