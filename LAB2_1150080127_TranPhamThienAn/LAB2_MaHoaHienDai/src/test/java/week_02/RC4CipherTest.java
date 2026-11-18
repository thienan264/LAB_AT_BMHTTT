package week_02;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import static org.junit.jupiter.api.Assertions.*;

class RC4CipherTest extends CipherFileSupport {
 @Test @DisplayName("RC4-01: Bản mã HEX khớp mẫu trong Word")
 void mauTrongWord() {
  assertEquals("BBF316E8D940AF0AD3", RC4Cipher.encrypt("Plaintext", "Key"));
  assertEquals("Plaintext", RC4Cipher.decrypt("BBF316E8D940AF0AD3", "Key"));
 }

 @Test @DisplayName("RC4-02: Mã hóa và giải mã đúng tiếng Việt")
 void tiengViet() {
  String text = "Xin chào Lab 2 - Mã hóa hiện đại!";
  assertEquals(text, RC4Cipher.decrypt(RC4Cipher.encrypt(text, "Key"), "Key"));
 }

 @Test @DisplayName("RC4-03: Khóa trống và HEX sai phải báo lỗi")
 void duLieuSai() {
  assertThrows(IllegalArgumentException.class, () -> RC4Cipher.encrypt("Plaintext", ""));
  assertThrows(IllegalArgumentException.class, () -> RC4Cipher.decrypt("XYZ", "Key"));
 }

 @Test @DisplayName("RC4-04: Lưu và mở lại bản mã HEX")
 void luuMoFile() throws Exception {
  String encrypted = RC4Cipher.encrypt("Plaintext", "Key");
  assertEquals("Plaintext", RC4Cipher.decrypt(luuMo(encrypted), "Key"));
 }
}
