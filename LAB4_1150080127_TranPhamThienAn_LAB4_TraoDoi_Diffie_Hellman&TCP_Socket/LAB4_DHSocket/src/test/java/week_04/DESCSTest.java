package week_04;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DESCSTest {
 private final String key = "0123456789ABCDEF"; // khóa chỉ dùng cho test
 @Test
 void maHoaGiaiMaTiengViet() throws Exception {
 String text = "Xin chào mã hoá bằng khoá chung !!!!";
 assertEquals(text, CryptoUtil.decryptDes(CryptoUtil.encryptDes(text, key), key));
 }
 @Test
 void ivNgauNhien() throws Exception {
 String c1 = CryptoUtil.encryptDes("HELLO DES", key);
 String c2 = CryptoUtil.encryptDes("HELLO DES", key);
 assertNotEquals(c1, c2);
 assertEquals("HELLO DES", CryptoUtil.decryptDes(c1, key));
 assertEquals("HELLO DES", CryptoUtil.decryptDes(c2, key));
 }
 @Test
 void khoaKhongDu8Byte() {
 assertThrows(IllegalArgumentException.class, () -> CryptoUtil.encryptDes("HELLO", "0123"));
 }
}
