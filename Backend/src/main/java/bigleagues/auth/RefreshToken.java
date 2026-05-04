package bigleagues.auth;

import java.time.Instant;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.security.MessageDigest;

import org.json.JSONObject;

import bigleagues.admin.keys.KeyEntity;
import bigleagues.admin.keys.KeyService;
import bigleagues.users.User;
import bigleagues.users.UserRepository;
import lombok.Getter;

@Getter
public class RefreshToken {

  private static final Base64.Encoder B64_ENC = Base64.getUrlEncoder().withoutPadding();
  private static final Base64.Decoder B64_DEC = Base64.getUrlDecoder();

  private static final String HMAC_ALG = "HmacSHA256";

  @Getter
  public class Payload {
    Long sub;
    long scope;
    short kid;
  }

  private byte[] signingKey;
  private Payload payload;
  private String signature;
  private Instant exp;
  private Instant iss;

  private RefreshToken() {
    this.payload = new Payload();
  }

  public RefreshToken(Long userId, long scope, KeyEntity keyEntity) {
    this.signingKey = keyEntity.getKey();
    this.iss = Instant.now();
    this.exp = this.iss.plusSeconds(60 * 60 * 24 * 30); // 30 Days

    this.payload = new Payload();
    this.payload.sub = userId;
    this.payload.scope = scope;
    this.payload.kid = keyEntity.getKeyId();
  }

  public String toBase64String() {
    try {
      JSONObject payloadObj = new JSONObject();
      payloadObj.put("sub", this.payload.sub);
      payloadObj.put("scope", this.payload.scope);
      payloadObj.put("iss", this.iss.getEpochSecond());
      payloadObj.put("exp", this.exp.getEpochSecond());
      payloadObj.put("kid", this.payload.kid);

      String payloadB64 = B64_ENC.encodeToString(payloadObj.toString().getBytes());

      Mac mac = Mac.getInstance(HMAC_ALG);
      mac.init(new SecretKeySpec(this.signingKey, HMAC_ALG));

      byte[] sig = mac.doFinal(payloadB64.getBytes());
      this.signature = B64_ENC.encodeToString(sig);

      return payloadB64 + "." + this.signature;

    } catch (Exception e) {
      throw new RuntimeException("Error generating refresh token", e);
    }
  }

  // Updated to require KeyService for lookup
  public static RefreshToken parse(String tokenStr, KeyService keyService) {
    String[] parts = tokenStr.split("\\.");
    if (parts.length != 2) {
      throw new IllegalArgumentException("Invalid Refresh Token format. Expected 2 parts.");
    }

    String payloadB64 = parts[0];
    String signatureB64 = parts[1];

    // Decode payload first to find the Key ID
    JSONObject payloadObj = new JSONObject(new String(B64_DEC.decode(payloadB64)));
    short kid = (short) payloadObj.getInt("kid");

    // Fetch the correct key
    KeyEntity k = keyService.getKey("refreshToken", kid);
    if (k == null) {
      throw new SecurityException("Signing key not found or expired");
    }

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

    long expSeconds = payloadObj.getLong("exp");
    if (Instant.now().getEpochSecond() > expSeconds) {
      throw new SecurityException("Refresh token has expired");
    }

    RefreshToken token = new RefreshToken();
    token.signingKey = k.getKey();
    token.signature = signatureB64;
    token.iss = Instant.ofEpochSecond(payloadObj.getLong("iss"));
    token.exp = Instant.ofEpochSecond(expSeconds);

    token.payload.sub = payloadObj.getLong("sub");
    token.payload.scope = payloadObj.optLong("scope", 0L);
    token.payload.kid = kid;

    return token;
  }

  public static User getUser(UserRepository userRepository, String tokenString, KeyService keyService) {
    RefreshToken token = RefreshToken.parse(tokenString, keyService);
    return userRepository.findById(token.getPayload().getSub()).orElse(null);
  }
}
