package week_02;

import java.awt.Component;
import java.awt.Container;
import java.awt.Window;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

@Timeout(20)
class DESCipherTest {
 private final String plaintext = "Xin chào Lab 2 - Mã hóa hiện đại!";
 private final String key = "12345678";
 @TempDir Path folder;

 @Test
 @DisplayName("DES-01: Mã hóa và giải mã đúng câu tiếng Việt")
 void maHoaGiaiMa() throws Exception {
  String ciphertext = DESCipher.encrypt(plaintext, key);
  assertFalse(ciphertext.isEmpty());
  assertEquals(plaintext, DESCipher.decrypt(ciphertext, key));
 }

 @Test
 @DisplayName("DES-02: Mã hóa hai lần cho bản mã khác nhau")
 void ivNgauNhien() throws Exception {
  String first = DESCipher.encrypt(plaintext, key);
  String second = DESCipher.encrypt(plaintext, key);
  assertNotEquals(first, second);
  assertEquals(plaintext, DESCipher.decrypt(first, key));
  assertEquals(plaintext, DESCipher.decrypt(second, key));
 }

 @Test
 @DisplayName("DES-03: Dùng sai khóa không khôi phục được bản rõ")
 void saiKhoa() throws Exception {
  String ciphertext = DESCipher.encrypt(plaintext, key);
  try {
   assertNotEquals(plaintext, DESCipher.decrypt(ciphertext, "87654321"));
  } catch (javax.crypto.BadPaddingException ex) {
   // Theo tài liệu: sai khóa có thể báo lỗi đệm hoặc ra chữ vô nghĩa.
  }
 }

 @Test
 @DisplayName("DES-04: Khóa thiếu hoặc thừa byte phải báo lỗi")
 void doDaiKhoa() {
  assertThrows(IllegalArgumentException.class, () -> DESCipher.encrypt(plaintext, "1234567"));
  assertThrows(IllegalArgumentException.class, () -> DESCipher.encrypt(plaintext, "123456789"));
 }

 @Test
 @DisplayName("DES-05: Lưu rồi mở file và giải mã lại đúng")
 void luuMoFile() throws Exception {
  String ciphertext = DESCipher.encrypt(plaintext, key);
  Path file = folder.resolve("des_ciphertext.txt");
  AtomicReference<String> restored = new AtomicReference<>();
  chonFileTuDong(file, () -> {
   JTextArea area = new JTextArea(ciphertext);
   assertEquals(file.toString(), FileTextIO.saveText(null, area, "des_ciphertext.txt"));
  });
  chonFileTuDong(file, () -> {
   JTextArea area = new JTextArea();
   assertEquals(file.toString(), FileTextIO.openText(null, area));
   restored.set(area.getText());
  });
  assertEquals(ciphertext, restored.get());
  assertEquals(plaintext, DESCipher.decrypt(restored.get(), key));
 }

 // Hỗ trợ chọn file thay người dùng; vẫn gọi FileTextIO thật của bài.
 private void chonFileTuDong(Path file, Runnable action) throws Exception {
  AtomicReference<Throwable> error = new AtomicReference<>();
  SwingUtilities.invokeAndWait(() -> {
   long deadline = System.nanoTime() + 8_000_000_000L;
   Timer timer = new Timer(50, event -> {
    for (Window window : Window.getWindows()) {
     if (!window.isShowing()) continue;
     JFileChooser chooser = timChooser(window);
     if (chooser != null) {
      ((Timer) event.getSource()).stop();
      chooser.setCurrentDirectory(folder.toFile());
      chooser.setSelectedFile(file.toFile());
      chooser.approveSelection();
      return;
     }
    }
    if (System.nanoTime() > deadline) {
     ((Timer) event.getSource()).stop();
     error.set(new AssertionError("Không tìm thấy hộp thoại chọn file."));
     for (Window window : Window.getWindows()) window.dispose();
    }
   });
   timer.start();
   try { action.run(); } catch (Throwable ex) { error.set(ex); }
   finally { timer.stop(); }
  });
  if (error.get() != null) throw new AssertionError("Test lưu/mở file thất bại", error.get());
 }

 private JFileChooser timChooser(Component component) {
  if (component instanceof JFileChooser chooser) return chooser;
  if (component instanceof Container container) {
   for (Component child : container.getComponents()) {
    JFileChooser chooser = timChooser(child);
    if (chooser != null) return chooser;
   }
  }
  return null;
 }
}
