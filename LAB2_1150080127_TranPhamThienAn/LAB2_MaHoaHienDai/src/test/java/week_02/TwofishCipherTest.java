package week_02;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import static org.junit.jupiter.api.Assertions.*;

class TwofishCipherTest extends CipherFileSupport {
 private final String text = "Xin chào Lab 2 - Mã hóa hiện đại!";
 private final String key = "KhoaTwofish";

 @Test @DisplayName("Twofish-01: Generate IV tạo 16 byte dạng HEX")
 void taoIv() {
  String iv = TwofishCipher.newIv();
  assertTrue(iv.matches("[0-9A-F]{32}"));
 }

 @Test @DisplayName("Twofish-02: Đúng Key và IV thì giải mã đúng")
 void maHoaGiaiMa() throws Exception {
  String iv = TwofishCipher.newIv();
  assertEquals(text, TwofishCipher.decrypt(TwofishCipher.encrypt(text, key, iv), key, iv));
 }

 @Test @DisplayName("Twofish-03: IV sai độ dài phải báo lỗi")
 void ivSai() {
  assertThrows(IllegalArgumentException.class, () -> TwofishCipher.encrypt(text, key, "0011"));
 }

 @Test @DisplayName("Twofish-04: Lưu/mở khôi phục IV và bản mã")
 void luuMoFile() throws Exception {
  String iv = TwofishCipher.newIv();
  String encrypted = TwofishCipher.encrypt(text, key, iv);
  String content = luuMo(TwofishCipher.toFile(iv, encrypted));
  assertFalse(content.contains(key));
  String[] parts = TwofishCipher.fromFile(content);
  assertEquals(iv, parts[0]);
  assertEquals(encrypted, parts[1]);
  assertEquals(text, TwofishCipher.decrypt(parts[1], key, parts[0]));
 }
}
