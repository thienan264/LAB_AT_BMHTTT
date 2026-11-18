package week_02;
import java.awt.*;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

/** Chỉ hỗ trợ tự chọn file để các test dùng FileTextIO thật của bài. */
abstract class CipherFileSupport {
 @TempDir Path folder;

 String luuMo(String content) throws Exception {
  Path file = folder.resolve("ciphertext.txt");
  AtomicReference<String> restored = new AtomicReference<>();
  chonFile(file, () -> assertEquals(file.toString(), FileTextIO.saveString(null, content, "ciphertext.txt")));
  chonFile(file, () -> restored.set(FileTextIO.openString(null)));
  assertEquals(content, restored.get());
  return restored.get();
 }

 private void chonFile(Path file, Runnable action) throws Exception {
  AtomicReference<Throwable> error = new AtomicReference<>();
  SwingUtilities.invokeAndWait(() -> {
   long deadline = System.nanoTime() + 8_000_000_000L;
   Timer timer = new Timer(50, e -> {
    for (Window w : Window.getWindows()) {
     if (!w.isShowing()) continue;
     JFileChooser chooser = timChooser(w);
     if (chooser != null) {
      ((Timer) e.getSource()).stop();
      chooser.setCurrentDirectory(folder.toFile());
      chooser.setSelectedFile(file.toFile());
      chooser.approveSelection();
      return;
     }
    }
    if (System.nanoTime() > deadline) {
     ((Timer) e.getSource()).stop();
     error.set(new AssertionError("Không tìm thấy hộp thoại file trong 8 giây."));
     for (Window w : Window.getWindows()) w.dispose();
    }
   });
   timer.start();
   try { action.run(); } catch (Throwable ex) { error.set(ex); }
   finally { timer.stop(); }
  });
  if (error.get() != null) throw new AssertionError("Lưu/mở file thất bại", error.get());
 }

 private JFileChooser timChooser(Component c) {
  if (c instanceof JFileChooser chooser) return chooser;
  if (c instanceof Container container) for (Component child : container.getComponents()) {
   JFileChooser found = timChooser(child);
   if (found != null) return found;
  }
  return null;
 }
}
