package week_05;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.security.cert.*;
import java.security.interfaces.RSAPublicKey;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class SSLUtilTest {
 @Test void taoChungChiTuKy() throws Exception {
  X509Certificate c = SSLUtil.generate("lab5.local", "Truong Dai Hoc", "Khoa CNTT", "Ho Chi Minh", "Ho Chi Minh", "VN");
  c.verify(c.getPublicKey()); c.checkValidity();
  assertEquals(c.getSubjectX500Principal(), c.getIssuerX500Principal());
  assertTrue(c.getSubjectX500Principal().getName().contains("CN=lab5.local"));
  assertEquals(2048, ((RSAPublicKey)c.getPublicKey()).getModulus().bitLength());
  assertEquals("SHA256withRSA", c.getSigAlgName());
  assertEquals(365L * 86400000 + 60000, c.getNotAfter().getTime() - c.getNotBefore().getTime());
 }
 @Test void luuDocPem() throws Exception {
  X509Certificate c = SSLUtil.generate("lab5.local", "", "", "", "", "VN");
  byte[] pem = SSLUtil.toPem(c).getBytes(StandardCharsets.US_ASCII);
  X509Certificate loaded = (X509Certificate)CertificateFactory.getInstance("X.509").generateCertificate(new ByteArrayInputStream(pem));
  assertArrayEquals(c.getEncoded(), loaded.getEncoded());
  assertEquals(64, SSLUtil.fingerprint(loaded).length());
  assertEquals(SSLUtil.fingerprint(c), SSLUtil.fingerprint(loaded));
 }
 @Test void thieuCnVaSaiQuocGia() {
  assertThrows(IllegalArgumentException.class, () -> SSLUtil.generate("", "", "", "", "", "VN"));
  assertThrows(IllegalArgumentException.class, () -> SSLUtil.generate("lab5.local", "", "", "", "", "VNN"));
 }
}
