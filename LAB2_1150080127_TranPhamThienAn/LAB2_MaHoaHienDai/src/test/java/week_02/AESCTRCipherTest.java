package week_02;
import java.util.Base64;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import static org.junit.jupiter.api.Assertions.*;

class AESCTRCipherTest extends CipherFileSupport {
 private final String text = "Xin chào Lab 2 - Mã hóa hiện đại!";

 @Test @DisplayName("CTR-01: Generate Key/Nonce đúng 32 và 12 byte")
 void taoKhoaNonce() {
  assertEquals(32, Base64.getDecoder().decode(AESCTRCipher.newKey()).length);
  assertEquals(12, Base64.getDecoder().decode(AESCTRCipher.newNonce()).length);
 }

 @Test @DisplayName("CTR-02: Giải mã đúng văn bản dài, bản mã không đệm")
 void maHoaGiaiMa() throws Exception {
  String key = AESCTRCipher.newKey(), nonce = AESCTRCipher.newNonce();
  String longText = text.repeat(50);
  String encrypted = AESCTRCipher.encrypt(longText, key, nonce);
  assertEquals(longText, AESCTRCipher.decrypt(encrypted, key, nonce));
  assertEquals(CipherUtil.utf8(longText).length, Base64.getDecoder().decode(encrypted).length);
 }

 @Test @DisplayName("CTR-03: Key/Nonce sai độ dài phải báo lỗi")
 void doDaiSai() {
  assertThrows(IllegalArgumentException.class, () -> AESCTRCipher.encrypt(text, "YWJj", AESCTRCipher.newNonce()));
  assertThrows(IllegalArgumentException.class, () -> AESCTRCipher.encrypt(text, AESCTRCipher.newKey(), "YWJj"));
 }

 @Test @DisplayName("CTR-04: Lưu/mở khôi phục nonce và bản mã")
 void luuMoFile() throws Exception {
  String key = AESCTRCipher.newKey(), nonce = AESCTRCipher.newNonce();
  String encrypted = AESCTRCipher.encrypt(text, key, nonce);
  String content = luuMo(AESCTRCipher.toFile(nonce, encrypted));
  assertFalse(content.contains(key));
  String[] parts = AESCTRCipher.fromFile(content);
  assertEquals(nonce, parts[0]);
  assertEquals(encrypted, parts[1]);
  assertEquals(text, AESCTRCipher.decrypt(parts[1], key, parts[0]));
 }

 @Test @DisplayName("CTR-05: Bộ đếm bắt đầu từ 1 theo tài liệu")
 void boDemBatDauTuMot() throws Exception {
  String key = "AAECAwQFBgcICQoLDA0ODxAREhMUFRYXGBkaGxwdHh8=";
  String nonce = "AAECAwQFBgcICQoL";
  // Mẫu OpenSSL với khóa 00..1F và IV 00..0B || 00000001.
  assertEquals("vKe3cayoRvcp", AESCTRCipher.encrypt("Hello CTR", key, nonce));
 }
}
