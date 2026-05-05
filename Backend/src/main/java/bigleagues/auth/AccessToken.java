package bigleagues.auth;

import bigleagues.admin.keys.KeyEntity;
import bigleagues.admin.keys.KeyService;
import bigleagues.users.User;
import bigleagues.users.UserRepository;
import lombok.Getter;
import org.json.JSONObject;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;

public class AccessToken {

  private static final Base64.Encoder B64_ENC = Base64.getUrlEncoder().withoutPadding();
  private static final Base64.Decoder B64_DEC = Base64.getUrlDecoder();

  private static final String HMAC_ALG = "HmacSHA256";

  @Getter
  public class Header {
    public String kid; // Changed from short

    Header(String kid) {
      this.kid = kid;
    }

    public String alg = "HS256";
    public String typ = "JWT";

    public String toBase64String() {
      JSONObject obj = new JSONObject();
      obj.put("kid", this.kid);
      obj.put("alg", this.alg);
      obj.put("typ", this.typ);
      return B64_ENC.encodeToString(obj.toString().getBytes());
    }
  }

  @Getter
  public class MContent {
    long exp;
    long iat;
    Long sub;
    long scope;

    MContent(Long sub, long scope, int lifetime) {
      Instant now = Instant.now();
      this.iat = now.getEpochSecond();
      this.exp = now.plusSeconds(lifetime).getEpochSecond();
      this.sub = sub;
      this.scope = scope;
    }

    void inject(JSONObject obj) {
      obj.put("iat", this.iat);
      obj.put("exp", this.exp);
      obj.put("sub", this.sub);
      obj.put("scope", this.scope);
    }
  }

  @Getter
  private Header hdr;

  @Getter
  private MContent requiredContent;

  public JSONObject content = new JSONObject();
  private byte[] signingKey;

  public AccessToken(Long sub, long scope, KeyEntity keyEntity) {
    this.hdr = new Header(keyEntity.getKeyId());
    this.signingKey = keyEntity.getKey();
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
      mac.init(new SecretKeySpec(this.signingKey, HMAC_ALG));

      byte[] sig = mac.doFinal(signingInput.getBytes());
      String sigB64 = B64_ENC.encodeToString(sig);

      return signingInput + "." + sigB64;

    } catch (Exception e) {
      throw new RuntimeException(e);
    }
  }

  public static AccessToken parse(String tokenStr, KeyService keyService) {
    String[] parts = tokenStr.split("\\.");
    if (parts.length != 3) {
      throw new IllegalArgumentException("Invalid JWT format. Expected 3 parts.");
    }

    String headerB64 = parts[0];
    String payloadB64 = parts[1];
    String signatureB64 = parts[2];

    JSONObject headerObj = new JSONObject(new String(B64_DEC.decode(headerB64)));
    JSONObject payloadObj = new JSONObject(new String(B64_DEC.decode(payloadB64)));

    String kid = headerObj.getString("kid");

    KeyEntity k = keyService.getKey("accessToken", kid);
    if (k == null) {
      throw new SecurityException("Signing key not found or expired");
    }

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
    token.hdr = token.new Header(kid);
    token.hdr.alg = headerObj.optString("alg", "HS256");

    token.requiredContent = token.new MContent(payloadObj.getLong("sub"), payloadObj.optLong("scope", 0L), 0);
    token.requiredContent.iat = payloadObj.getLong("iat");
    token.requiredContent.exp = exp;

    token.content = payloadObj;

    return token;
  }

  public static User getUser(UserRepository userRepository, String authHeader, KeyService keyService) {
    if (authHeader == null)
      return null;
    String tokenString = authHeader.substring(7);
    AccessToken token = AccessToken.parse(tokenString, keyService);
    return userRepository.findById(token.getRequiredContent().getSub()).orElse(null);
  }
}
