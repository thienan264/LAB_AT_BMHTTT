package week_03;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class ECCCipherTest {
 @TempDir Path folder;
 @Test
 void maHoaGiaiMa() throws Exception {
 ECCCipher ecc = new ECCCipher();
 ecc.generateKeys();
 assertEquals("HELLO ECC", ecc.decrypt(ecc.encrypt("HELLO ECC")));
 }
 @Test
 void luuNapKhoa() throws Exception {
 ECCCipher ecc = new ECCCipher();
 ecc.generateKeys();
 String c = ecc.encrypt("HELLO ECC");
 Path file = folder.resolve("ecc_keys_thu_nghiem.txt");
 Files.writeString(file, CryptoSupport.toKeyFile(ecc.getPublicKeyBase64(), ecc.getPrivateKeyBase64()));
 String[] keys = CryptoSupport.fromKeyFile(Files.readString(file));
 ECCCipher loaded = new ECCCipher();
 loaded.loadKeys(keys[0], keys[1]);
 assertEquals("HELLO ECC", loaded.decrypt(c));
 }
 @Test
 void saiKhoa() throws Exception {
 ECCCipher ecc = new ECCCipher();
 ecc.generateKeys();
 String c = ecc.encrypt("HELLO ECC");
 ecc.generateKeys();
 assertThrows(javax.crypto.AEADBadTagException.class, () -> ecc.decrypt(c));
 }
}
