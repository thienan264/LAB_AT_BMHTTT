package week_05;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class BCryptUtilTest {
 @Test void dungVaSaiMatKhau() {
  String hash = BCryptUtil.hash("MatKhau@123");
  assertTrue(BCryptUtil.verify("MatKhau@123", hash));
  assertFalse(BCryptUtil.verify("MatKhau@124", hash));
 }
 @Test void saltMoiMoiLanBam() {
  String a = BCryptUtil.hash("MatKhau@123"), b = BCryptUtil.hash("MatKhau@123");
  assertNotEquals(a, b); assertEquals(60, a.length()); assertTrue(a.startsWith("$2a$12$"));
  assertTrue(BCryptUtil.verify("MatKhau@123", b));
 }
 @Test void matKhauNganVaHashKhongHopLe() {
  assertThrows(IllegalArgumentException.class, () -> BCryptUtil.hash("123"));
  assertThrows(IllegalArgumentException.class, () -> BCryptUtil.verify("MatKhau@123", "khongphaihash"));
 }
}
