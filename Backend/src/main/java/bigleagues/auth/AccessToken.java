package bigleagues.auth;

import bigleagues.KeyManager;
import bigleagues.users.Permissions;
import bigleagues.users.User;
import bigleagues.users.UserRepository;
import lombok.Getter;
import org.json.JSONObject;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.*;

public class AccessToken {

  private static final Base64.Encoder B64_ENC = Base64.getUrlEncoder().withoutPadding();
  private static final Base64.Decoder B64_DEC = Base64.getUrlDecoder();

  private static final String HMAC_ALG = "HmacSHA256";

  private static HashSet<AccessToken> issued = new HashSet<>();

  private class Header {
    public KeyManager.Key key;
    public String alg = "HS256";

    Header(KeyManager.Key key) {
      this.key = key;
    }

    public String toBase64String() {
      JSONObject obj = new JSONObject();
      obj.put("kid", Integer.toHexString(this.key.getId()));
      obj.put("alg", alg);
      obj.put("typ", "JWT");

      return B64_ENC.encodeToString(obj.toString().getBytes());
    }
  }

  @Getter
  public class MContent {
    long exp;
    long iat;
    Long sub;
    Long scope;

    MContent(Long sub, Long scope, int lifetime) {
      Instant now = Instant.now();
      this.iat = now.getEpochSecond();
      this.exp = now.plusSeconds(lifetime).getEpochSecond();
      this.sub = sub;
    }

    void inject(JSONObject obj) {
      obj.put("iat", this.iat);
      obj.put("exp", this.exp);
      obj.put("sub", this.sub);
    }
  }

  @Getter
  private Header hdr;

  @Getter
  private MContent requiredContent;

  public JSONObject content = new JSONObject();

  public AccessToken(Long sub, Long scope) {
    KeyManager.Key k = KeyManager.getKey("accessToken");
    this.hdr = new Header(k);
    this.requiredContent = new MContent(sub, scope, 60 * 60);
  }

  private AccessToken() {
  }

  public String toBase64String() {
    try {
      String headerB64 = this.hdr.toBase64String();

      this.requiredContent.inject(content);
      String payloadB64 = B64_ENC.encodeToString(content.toString().getBytes());

      String signingInput = headerB64 + "." + payloadB64;

      Mac mac = Mac.getInstance(HMAC_ALG);
      mac.init(new SecretKeySpec(this.hdr.key.getKey(), HMAC_ALG));

      byte[] sig = mac.doFinal(signingInput.getBytes());

      String sigB64 = B64_ENC.encodeToString(sig);

      return signingInput + "." + sigB64;

    } catch (Exception e) {
      throw new RuntimeException(e);
    }
  }

  public static AccessToken parse(String tokenStr) {
    String[] parts = tokenStr.split("\\.");
    if (parts.length != 3) {
      throw new IllegalArgumentException("Invalid JWT format. Expected 3 parts.");
    }

    String headerB64 = parts[0];
    String payloadB64 = parts[1];
    String signatureB64 = parts[2];

    JSONObject headerObj = new JSONObject(new String(B64_DEC.decode(headerB64)));
    JSONObject payloadObj = new JSONObject(new String(B64_DEC.decode(payloadB64)));

    KeyManager.Key k = KeyManager.getKey("accessToken");

    try {
      Mac mac = Mac.getInstance(HMAC_ALG);
      mac.init(new SecretKeySpec(k.getKey(), HMAC_ALG));
      String signingInput = headerB64 + "." + payloadB64;
      byte[] expectedSigBytes = mac.doFinal(signingInput.getBytes());
      String expectedSigB64 = B64_ENC.encodeToString(expectedSigBytes);

      if (!MessageDigest.isEqual(expectedSigB64.getBytes(), signatureB64.getBytes())) {
        throw new SecurityException("Invalid token signature");
      }
    } catch (Exception e) {
      throw new RuntimeException("Error verifying JWT signature", e);
    }

    long exp = payloadObj.getLong("exp");
    if (Instant.now().getEpochSecond() > exp) {
      throw new SecurityException("Token has expired");
    }

    AccessToken token = new AccessToken();
    token.hdr = token.new Header(k);
    token.hdr.alg = headerObj.optString("alg", "HS256");

    token.requiredContent = token.new MContent(payloadObj.getLong("sub"), payloadObj.getLong("scope"), 0);
    token.requiredContent.iat = payloadObj.getLong("iat");
    token.requiredContent.exp = exp;

    token.content = payloadObj;

    return token;
  }

  public static User getUser(UserRepository userRepository, String authHeader) {
    String tokenString = authHeader.substring(7);
    AccessToken token = AccessToken.parse(tokenString);

    Long userId = token.getRequiredContent().getSub();

    User user = userRepository.findById(userId).get();

    return user;
  }
}
