package week_02;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.JOptionPane;
import javax.swing.JPasswordField;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

/** Kiểm tra đăng ký, đăng nhập và lịch sử bằng database Lab 2 thật. */
class UserDaoTest {
 private String username;
 private final char[] appPassword = "MatKhauTest2026".toCharArray();

 @BeforeAll
 static void ketNoiSQL() throws Exception {
  String environmentPassword = System.getenv("LAB2_DB_PASSWORD");
  char[] sqlPassword;
  if (environmentPassword != null && !environmentPassword.isEmpty()) {
   sqlPassword = environmentPassword.toCharArray();
  } else {
   AtomicReference<char[]> entered = new AtomicReference<>();
   SwingUtilities.invokeAndWait(() -> {
    JPasswordField field = new JPasswordField();
    int answer = JOptionPane.showConfirmDialog(null,
      new Object[]{"Nhập mật khẩu SQL của lab2_user (127.0.0.1:14333):", field},
      "Kết nối SQL để chạy test", JOptionPane.OK_CANCEL_OPTION);
    if (answer == JOptionPane.OK_OPTION) entered.set(field.getPassword());
   });
   sqlPassword = entered.get();
  }
  assertNotNull(sqlPassword, "Đã hủy nhập mật khẩu; chưa thể kiểm tra SQL.");
  DbConfig.set("127.0.0.1", 14333, "LAB2_MaHoaHienDai", "lab2_user", sqlPassword);
  try (Connection con = DbConfig.open()) { assertTrue(con.isValid(5)); }
 }

 @BeforeEach
 void taoTaiKhoanTest() throws Exception {
  username = "test_" + UUID.randomUUID().toString().replace("-", "");
  UserDao.register(username, appPassword);
 }

 @AfterEach
 void donDuLieuTest() throws Exception {
  if (username == null) return;
  try (Connection con = DbConfig.open()) {
   for (String sql : new String[]{"DELETE FROM dbo.crypto_history WHERE app_username = ?",
                                 "DELETE FROM dbo.app_users WHERE username = ?"}) {
    try (PreparedStatement ps = con.prepareStatement(sql)) {
     ps.setString(1, username);
     ps.executeUpdate();
    }
   }
  }
 }

 @AfterAll
 static void dongKetNoi() { DbConfig.clear(); }

 @Test @DisplayName("User-01: Đăng ký tạo tài khoản, lưu salt và hash")
 void dangKy() throws Exception {
  try (Connection con = DbConfig.open(); PreparedStatement ps = con.prepareStatement(
    "SELECT salt, password_hash FROM dbo.app_users WHERE username = ?")) {
   ps.setString(1, username);
   try (ResultSet rs = ps.executeQuery()) {
    assertTrue(rs.next());
    assertEquals(16, rs.getBytes(1).length);
    assertEquals(32, rs.getBytes(2).length);
   }
  }
 }

 @Test @DisplayName("User-02: Đăng ký trùng username phải báo lỗi")
 void trungUsername() {
  assertThrows(IllegalArgumentException.class, () -> UserDao.register(username, appPassword));
 }

 @Test @DisplayName("User-03: Đăng nhập đúng/sai mật khẩu và tạo Ticket")
 void dangNhap() throws Exception {
  assertTrue(UserDao.login(username, appPassword));
  assertFalse(UserDao.login(username, "SaiMatKhau2026".toCharArray()));
  assertTrue(UserDao.newTicket().matches("[0-9A-F]{32}"));
 }

 @Test @DisplayName("User-04: Ghi và tải lịch sử đăng ký, đăng nhập, mã hóa, giải mã")
 void lichSu() throws Exception {
  Set<String> expected = Set.of("REGISTER", "LOGIN", "ENCRYPT", "DECRYPT");
  for (String operation : expected) {
   assertTrue(HistoryDao.tryInsert("AES", operation, username, 0, 0).contains("Đã lưu lịch sử"));
  }
  var model = HistoryDao.loadLatest(50);
  Set<String> actual = new HashSet<>();
  for (int i = 0; i < model.getRowCount(); i++) {
   if (username.equals(model.getValueAt(i, 4))) {
    assertEquals("AES", model.getValueAt(i, 2));
    actual.add((String) model.getValueAt(i, 3));
   }
  }
  assertEquals(expected, actual);
 }
}
