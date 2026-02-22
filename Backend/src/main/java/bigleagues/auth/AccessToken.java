package bigleagues.auth;

import bigleagues.KeyManager;
import lombok.Getter;
import org.json.JSONObject;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.time.Instant;
import java.util.Base64;

public class AccessToken {

  private static final Base64.Encoder B64 = Base64.getUrlEncoder().withoutPadding();

  private static final String HMAC_ALG = "HmacSHA256";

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

      return B64.encodeToString(obj.toString().getBytes());
    }
  }

  private class MContent {
    long exp;
    long iat;
    int sub;

    MContent(int sub, int lifetime) {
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
  private MContent required_content;

  public JSONObject content = new JSONObject();

  AccessToken(int sub) {
    KeyManager.Key k = KeyManager.getKey("accessToken");
    this.hdr = new Header(k);
    this.required_content = new MContent(sub, 60 * 15);
  }

  public String toBase64String() {
    try {
      String headerB64 = this.hdr.toBase64String();

      this.required_content.inject(content);
      String payloadB64 = B64.encodeToString(content.toString().getBytes());

      String signingInput = headerB64 + "." + payloadB64;

      Mac mac = Mac.getInstance(HMAC_ALG);
      mac.init(new SecretKeySpec(this.hdr.key.getKey(), HMAC_ALG));

      byte[] sig = mac.doFinal(signingInput.getBytes());

      String sigB64 = B64.encodeToString(sig);

      return signingInput + "." + sigB64;

    } catch (Exception e) {
      throw new RuntimeException(e);
    }
  }
}
