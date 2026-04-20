package bigleagues.auth;

import java.time.Instant;
import java.util.*;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.security.MessageDigest;

import org.json.JSONObject;

import bigleagues.KeyManager;
import bigleagues.users.User;
import bigleagues.users.UserRepository;
import lombok.Getter;

@Getter
public class RefreshToken {
  private static HashSet<String> issued = new HashSet<>();

  private static final Base64.Encoder B64_ENC = Base64.getUrlEncoder().withoutPadding();
  private static final Base64.Decoder B64_DEC = Base64.getUrlDecoder();

  private static final String HMAC_ALG = "HmacSHA256";

  @Getter
  public class Payload {
    Long sub;
    int scope;
  }

  private KeyManager.Key key;
  private Payload payload;
  private String signature;
  private Instant exp;
  private Instant iss;

  private RefreshToken() {
    this.payload = new Payload();
  }

  public RefreshToken(Long userId, int scope) {
    this.key = KeyManager.getKey("refreshToken");
    this.iss = Instant.now();
    this.exp = this.iss.plusSeconds(60 * 60 * 24 * 30);

    this.payload = new Payload();
    this.payload.sub = userId;
    this.payload.scope = scope;
  }

  public String toBase64String() {
    try {
      JSONObject payloadObj = new JSONObject();
      payloadObj.put("sub", this.payload.sub);
      payloadObj.put("scope", this.payload.scope);
      payloadObj.put("iss", this.iss.getEpochSecond());
      payloadObj.put("exp", this.exp.getEpochSecond());

      String payloadB64 = B64_ENC.encodeToString(payloadObj.toString().getBytes());

      Mac mac = Mac.getInstance(HMAC_ALG);
      mac.init(new SecretKeySpec(this.key.getKey(), HMAC_ALG));

      byte[] sig = mac.doFinal(payloadB64.getBytes());
      this.signature = B64_ENC.encodeToString(sig);

      String tokenStr = payloadB64 + "." + this.signature;

      issued.add(tokenStr);

      return tokenStr;

    } catch (Exception e) {
      throw new RuntimeException("Error generating refresh token", e);
    }
  }

  public static RefreshToken parse(String tokenStr) {
    String[] parts = tokenStr.split("\\.");
    if (parts.length != 2) {
      throw new IllegalArgumentException("Invalid Refresh Token format. Expected 2 parts.");
    }

    String payloadB64 = parts[0];
    String signatureB64 = parts[1];

    KeyManager.Key k = KeyManager.getKey("refreshToken");

    try {
      Mac mac = Mac.getInstance(HMAC_ALG);
      mac.init(new SecretKeySpec(k.getKey(), HMAC_ALG));
      byte[] expectedSigBytes = mac.doFinal(payloadB64.getBytes());
      String expectedSigB64 = B64_ENC.encodeToString(expectedSigBytes);

      if (!MessageDigest.isEqual(expectedSigB64.getBytes(), signatureB64.getBytes())) {
        throw new SecurityException("Invalid refresh token signature");
      }
    } catch (Exception e) {
      throw new RuntimeException("Error verifying refresh token signature", e);
    }

    JSONObject payloadObj = new JSONObject(new String(B64_DEC.decode(payloadB64)));

    long expSeconds = payloadObj.getLong("exp");
    if (Instant.now().getEpochSecond() > expSeconds) {
      issued.remove(tokenStr);
      throw new SecurityException("Refresh token has expired");
    }

    // TODO: Switch this to database
    if (!issued.contains(tokenStr)) {
      throw new SecurityException("Refresh token is unrecognized or revoked");
    }

    RefreshToken token = new RefreshToken();
    token.key = k;
    token.signature = signatureB64;
    token.iss = Instant.ofEpochSecond(payloadObj.getLong("iss"));
    token.exp = Instant.ofEpochSecond(expSeconds);

    token.payload.sub = payloadObj.getLong("sub");
    token.payload.scope = payloadObj.getInt("scope");

    return token;
  }

  public static User getUser(UserRepository userRepository, String tokenString) {
    RefreshToken token = RefreshToken.parse(tokenString);
    Long userId = token.getPayload().getSub();
    return userRepository.findById(userId).orElseThrow(() -> new RuntimeException("User not found"));
  }

  public static void revoke(String tokenStr) {
    issued.remove(tokenStr);
  }
}
