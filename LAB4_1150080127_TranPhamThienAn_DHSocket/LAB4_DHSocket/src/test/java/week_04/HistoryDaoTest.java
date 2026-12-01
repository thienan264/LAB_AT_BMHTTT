package week_04;
import javax.swing.JOptionPane;
import javax.swing.JPasswordField;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Hai test SQL chỉ đọc, không thêm hay xóa lịch sử thực hành. */
class HistoryDaoTest {
 @BeforeAll
 static void ketNoi() throws Exception {
 String password = System.getenv("LAB4_DB_PASSWORD");
 if (password == null) {
 JPasswordField field = new JPasswordField(20);
 int[] answer = new int[1];
 SwingUtilities.invokeAndWait(() -> answer[0] = JOptionPane.showConfirmDialog(null,
 new Object[] {"Nhập mật khẩu SQL của lab4_user để chạy test:", field},
 "Test SQL Lab 4", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE));
 if (answer[0] != JOptionPane.OK_OPTION) throw new IllegalStateException("Chưa nhập mật khẩu SQL.");
 password = new String(field.getPassword());
 }
 DbConfig.set(value("LAB4_DB_SERVER", "127.0.0.1"),
 Integer.parseInt(value("LAB4_DB_PORT", "14333")),
 value("LAB4_DB_NAME", "LAB4_DHSocket"),
 value("LAB4_DB_USER", "lab4_user"), password.toCharArray());
 }
 static String value(String name, String defaultValue) {
 String value = System.getenv(name);
 return value == null ? defaultValue : value;
 }
 @AfterAll
 static void dong() { DbConfig.clear(); }
 @Test
 void ketNoiDatabase() throws Exception {
 try (java.sql.Connection con = DbConfig.open()) {
 assertEquals(value("LAB4_DB_NAME", "LAB4_DHSocket"), con.getCatalog());
 assertTrue(DbConfig.test().contains("Kết nối thành công"));
 }
 }
 @Test
 void taiLichSu() throws Exception {
 DefaultTableModel model = HistoryDao.loadLatest(50);
 assertEquals(5, model.getColumnCount());
 assertTrue(model.getRowCount() <= 50);
 for (int i = 0; i < model.getRowCount(); i++) {
 assertFalse(model.getValueAt(i, 3).toString().isBlank());
 
 assertTrue(java.util.Set.of("SUCCESS", "FAIL").contains(model.getValueAt(i, 4)));
 assertFalse(model.isCellEditable(i, 0));
 }
 }
}
