package week_03;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RSA_AES_CipherTest {
 @Test
 void vanBanDai() throws Exception {
 RSA_AES_Cipher cipher = new RSA_AES_Cipher();
 cipher.generateKeys();
 String text = "HELLO RSA + AES. ".repeat(100);
 String c = cipher.encrypt(text);
 assertTrue(text.length() > 1000);
 assertEquals(text, cipher.decrypt(c));
 System.out.println("RSA-AES: " + text.length() + " ky tu, giai ma dung toan van.");
 }
 @Test
 void suaBanMa() throws Exception {
 RSA_AES_Cipher cipher = new RSA_AES_Cipher();
 cipher.generateKeys();
 byte[] data = CryptoSupport.unb64(cipher.encrypt("HELLO RSA + AES. ".repeat(100)));
 data[data.length - 17] ^= 1; // sửa dữ liệu AES, giữ nguyên khóa và nonce
 String c = CryptoSupport.b64(data);
 assertThrows(javax.crypto.AEADBadTagException.class, () -> cipher.decrypt(c));
 }
 @Test
 void napLaiKhoa() throws Exception {
 RSA_AES_Cipher cipher = new RSA_AES_Cipher();
 cipher.generateKeys();
 String c = cipher.encrypt("HELLO RSA + AES");
 RSA_AES_Cipher loaded = new RSA_AES_Cipher();
 loaded.loadKeys(cipher.getPublicKeyBase64(), cipher.getPrivateKeyBase64());
 assertEquals("HELLO RSA + AES", loaded.decrypt(c));
 }
}
