package week_02;
import java.util.Base64;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import static org.junit.jupiter.api.Assertions.*;

class AESCipherTest extends CipherFileSupport {
 private final String text = "Xin chào Lab 2 - Mã hóa hiện đại!";
 private final String key = "MatKhauAES@2026";

 @Test @DisplayName("AES-01: Mã hóa và giải mã đúng câu mẫu")
 void maHoaGiaiMa() throws Exception {
  String encrypted = AESCipher.encrypt(text, key);
  assertFalse(encrypted.isEmpty());
  assertEquals(text, AESCipher.decrypt(encrypted, key));
 }

 @Test @DisplayName("AES-02: Sai khóa phải báo lỗi xác thực GCM")
 void saiKhoa() throws Exception {
  String encrypted = AESCipher.encrypt(text, key);
  assertThrows(javax.crypto.AEADBadTagException.class, () -> AESCipher.decrypt(encrypted, "SaiMatKhauAES"));
 }

 @Test @DisplayName("AES-03: Sửa bản mã phải bị phát hiện")
 void suaBanMa() throws Exception {
  byte[] bytes = Base64.getDecoder().decode(AESCipher.encrypt(text, key));
  bytes[28] ^= 1; // Sửa một byte dữ liệu sau salt 16 byte và nonce 12 byte.
  String changed = Base64.getEncoder().encodeToString(bytes);
  assertThrows(javax.crypto.AEADBadTagException.class, () -> AESCipher.decrypt(changed, key));
 }

 @Test @DisplayName("AES-04: Lưu và mở file rồi giải mã đúng")
 void luuMoFile() throws Exception {
  String encrypted = AESCipher.encrypt(text, key);
  assertEquals(text, AESCipher.decrypt(luuMo(encrypted), key));
 }
}
