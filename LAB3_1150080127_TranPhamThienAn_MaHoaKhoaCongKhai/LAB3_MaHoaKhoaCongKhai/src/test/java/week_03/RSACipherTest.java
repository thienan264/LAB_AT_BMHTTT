package week_03;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RSACipherTest {
 @Test
 void rsa2048() throws Exception {
 RSACipher rsa = new RSACipher();
 rsa.generateKeys(2048);
 String c = rsa.encrypt("HELLO RSA");
 assertEquals("HELLO RSA", rsa.decrypt(c));
 assertEquals(344, c.length());
 assertEquals(190, rsa.maxPlaintextBytes());
 }
 @Test
 void rsa3072() throws Exception {
 RSACipher rsa = new RSACipher();
 rsa.generateKeys(3072);
 String c = rsa.encrypt("HELLO RSA");
 assertEquals("HELLO RSA", rsa.decrypt(c));
 assertEquals(512, c.length());
 assertEquals(318, rsa.maxPlaintextBytes());
 }
 @Test
 void gioiHanBanRo() throws Exception {
 for (int bits : new int[] {2048, 3072}) {
 RSACipher rsa = new RSACipher();
 rsa.generateKeys(bits);
 String text = "A".repeat(bits == 2048 ? 190 : 318);
 assertEquals(text, rsa.decrypt(rsa.encrypt(text)));
 assertThrows(IllegalArgumentException.class, () -> rsa.encrypt(text + "A"));
 }
 }
 @Test
 void oaepNgauNhien() throws Exception {
 RSACipher rsa = new RSACipher();
 rsa.generateKeys(2048);
 String c1 = rsa.encrypt("HELLO RSA"), c2 = rsa.encrypt("HELLO RSA");
 assertNotEquals(c1, c2);
 assertEquals("HELLO RSA", rsa.decrypt(c1));
 assertEquals("HELLO RSA", rsa.decrypt(c2));
 }
 @Test
 void saiKhoa() throws Exception {
 RSACipher rsa = new RSACipher();
 rsa.generateKeys(2048);
 String c = rsa.encrypt("HELLO RSA");
 rsa.generateKeys(2048);
 assertThrows(javax.crypto.BadPaddingException.class, () -> rsa.decrypt(c));
 }
}
