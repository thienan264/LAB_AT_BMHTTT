package week_04;
import java.security.KeyPair;
import java.nio.file.Files;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class KeyExchangeTest {
 @Test
 void biMatChungVaVanTay() throws Exception {
 KeyPair alice = CryptoUtil.generateDhKeyPair();
 KeyPair bob = CryptoUtil.generateDhKeyPair(alice.getPublic());
 byte[] a = CryptoUtil.sharedSecret(alice.getPrivate(), bob.getPublic());
 byte[] b = CryptoUtil.sharedSecret(bob.getPrivate(), alice.getPublic());
 assertEquals(256, a.length);
 assertArrayEquals(a, b);
 assertEquals(CryptoUtil.fingerprint(a), CryptoUtil.fingerprint(b));
 }
 @Test
 void khoaDesVaAes() throws Exception {
 KeyPair alice = CryptoUtil.generateDhKeyPair();
 KeyPair bob = CryptoUtil.generateDhKeyPair(alice.getPublic());
 byte[] a = CryptoUtil.sharedSecret(alice.getPrivate(), bob.getPublic());
 byte[] b = CryptoUtil.sharedSecret(bob.getPrivate(), alice.getPublic());
 assertArrayEquals(CryptoUtil.deriveDesKey(a), CryptoUtil.deriveDesKey(b));
 assertArrayEquals(CryptoUtil.deriveAesKey(a), CryptoUtil.deriveAesKey(b));
 assertEquals(8, CryptoUtil.deriveDesKey(a).length);
 assertEquals(16, CryptoUtil.deriveAesKey(a).length);
 }
 @Test
 void luuDocTepTraoDoi() throws Exception {
 String name = "test_" + UUID.randomUUID();
 KeyPair alice = CryptoUtil.generateDhKeyPair();
 try {
 LocalExchange.savePublicKey(name + ".pub", alice.getPublic());
 assertArrayEquals(alice.getPublic().getEncoded(), LocalExchange.loadPublicKey(name + ".pub").getEncoded());
 LocalExchange.saveText(name + ".txt", "0123456789ABCDEF");
 assertEquals("0123456789ABCDEF", LocalExchange.loadText(name + ".txt"));
 } finally {
 Files.deleteIfExists(LocalExchange.DIR.resolve(name + ".pub"));
 Files.deleteIfExists(LocalExchange.DIR.resolve(name + ".txt"));
 }
 }
}
