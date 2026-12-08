package week_05;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;
class FileHashUtilTest {
 @TempDir Path folder;
 @Test void bamTepAbc() throws Exception {
  Path f = folder.resolve("abc.txt"); Files.writeString(f, "abc", StandardCharsets.UTF_8);
  assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", FileHashUtil.sha256(f));
 }
 @Test void luuSuaVaKhoiPhuc() throws Exception {
  Path f = folder.resolve("hopdong.txt");
  String text = "Hợp đồng số 01/2026. Bên A trả cho bên B 10.000.000 đồng.";
  Files.writeString(f, text, StandardCharsets.UTF_8);
  assertTrue(Files.exists(FileHashUtil.saveHash(f)));
  assertTrue(FileHashUtil.verify(f));
  Files.writeString(f, text.replace("10.000.000", "90.000.000"), StandardCharsets.UTF_8);
  assertFalse(FileHashUtil.verify(f));
  Files.writeString(f, text, StandardCharsets.UTF_8);
  assertTrue(FileHashUtil.verify(f));
 }
 @Test void chuaLuuHash() throws Exception {
  Path f = folder.resolve("moi.txt"); Files.writeString(f, "abc");
  assertThrows(IllegalStateException.class, () -> FileHashUtil.verify(f));
 }
}
