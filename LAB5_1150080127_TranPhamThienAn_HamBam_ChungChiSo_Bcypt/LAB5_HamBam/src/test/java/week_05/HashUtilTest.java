package week_05;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class HashUtilTest {
 @Test void md5Abc() throws Exception {
  assertEquals("900150983cd24fb0d6963f7d28e17f72", MD5Util.md5("abc"));
 }
 @Test void shaAbc() throws Exception {
  assertEquals("a9993e364706816aba3e25717850c26c9cd0d89d", SHAUtil.sha1("abc"));
  assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", SHAUtil.sha256("abc"));
  assertEquals("ddaf35a193617abacc417349ae20413112e6fa4e89a97ea20a9eeee64b55d39a2192992a274fc1a836ba3c23a3feebbd454d4423643ce80e2a9ac94fa54ca49f", SHAUtil.sha512("abc"));
 }
 @Test void thayMotKyTu() throws Exception {
  assertEquals("4911e516e5aa21d327512e0c8b197616", MD5Util.md5("abd"));
  assertNotEquals(SHAUtil.sha256("abc"), SHAUtil.sha256("abd"));
 }
 @Test void chuoiRongVaVanBanDai() throws Exception {
  assertEquals("d41d8cd98f00b204e9800998ecf8427e", MD5Util.md5(""));
  assertEquals(32, MD5Util.md5("Hợp đồng tiếng Việt. ".repeat(100)).length());
  assertEquals(128, SHAUtil.sha512("Hợp đồng tiếng Việt. ".repeat(100)).length());
 }
}
