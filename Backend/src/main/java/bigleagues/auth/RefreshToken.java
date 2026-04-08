package bigleagues.auth;

import java.time.Instant;
import java.util.*;

import bigleagues.KeyManager;
import bigleagues.users.User;

public class RefreshToken {
  private static HashSet<RefreshToken> issued = new HashSet<>();

  private static final Base64.Encoder B64_ENC = Base64.getUrlEncoder().withoutPadding();
  private static final Base64.Decoder B64_DEC = Base64.getUrlDecoder();

  private static final String HMAC_ALG = "HmacSHA256";

  public class Payload {
    User sub;
    int scope;
  }

  private KeyManager.Key key;
  private Payload payload;
  private String signature;
  private Instant exp;
  private Instant iss;

  public static RefreshToken parse(String tokenStr) {
    return null;
  }
}
