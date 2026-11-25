package week_03;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ECCSignatureTest {
 @Test
 void chuKyHopLe() throws Exception {
 ECCSignature ecdsa = new ECCSignature();
 ecdsa.generateKeys();
 assertTrue(ecdsa.verify("THONG DIEP A", ecdsa.sign("THONG DIEP A")));
 }
 @Test
 void suaThongDiep() throws Exception {
 ECCSignature ecdsa = new ECCSignature();
 ecdsa.generateKeys();
 String signature = ecdsa.sign("THONG DIEP A");
 assertFalse(ecdsa.verify("THONG DIEP B", signature));
 }
 @Test
 void doiKhoaXacMinh() throws Exception {
 ECCSignature ecdsa = new ECCSignature();
 ecdsa.generateKeys();
 String signature = ecdsa.sign("THONG DIEP A");
 ecdsa.generateKeys();
 assertFalse(ecdsa.verify("THONG DIEP A", signature));
 }
 @Test
 void chiCoKhoaCongKhai() throws Exception {
 ECCSignature signer = new ECCSignature();
 signer.generateKeys();
 String signature = signer.sign("THONG DIEP A");
 String[] keys = CryptoSupport.fromKeyFile("PUBLIC=" + signer.getPublicKeyBase64());
 ECCSignature receiver = new ECCSignature();
 receiver.loadKeys(keys[0], keys[1]);
 assertTrue(receiver.verify("THONG DIEP A", signature));
 assertThrows(IllegalStateException.class, () -> receiver.sign("THONG DIEP A"));
 }
}
