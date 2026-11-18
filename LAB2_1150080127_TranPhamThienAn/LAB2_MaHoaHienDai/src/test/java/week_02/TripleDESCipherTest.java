package week_02;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import static org.junit.jupiter.api.Assertions.*;

class TripleDESCipherTest extends CipherFileSupport {
 private final String text = "Xin chào Lab 2 - Mã hóa hiện đại!";
 private final String key = "123456789012345678901234";

 @Test @DisplayName("3DES-01: Mã hóa và giải mã đúng câu mẫu")
 void maHoaGiaiMa() throws Exception {
  String encrypted = TripleDESCipher.encrypt(text, key);
  assertFalse(encrypted.isEmpty());
  assertEquals(text, TripleDESCipher.decrypt(encrypted, key));
 }

 @Test @DisplayName("3DES-02: IV ngẫu nhiên làm bản mã khác nhau")
 void ivNgauNhien() throws Exception {
  assertNotEquals(TripleDESCipher.encrypt(text, key), TripleDESCipher.encrypt(text, key));
 }

 @Test @DisplayName("3DES-03: Khóa 23 hoặc 25 byte phải báo lỗi")
 void doDaiKhoa() {
  assertThrows(IllegalArgumentException.class, () -> TripleDESCipher.encrypt(text, key.substring(1)));
  assertThrows(IllegalArgumentException.class, () -> TripleDESCipher.encrypt(text, key + "5"));
 }

 @Test @DisplayName("3DES-04: Lưu và mở lại bản mã")
 void luuMoFile() throws Exception {
  String encrypted = TripleDESCipher.encrypt(text, key);
  assertEquals(text, TripleDESCipher.decrypt(luuMo(encrypted), key));
 }
}
