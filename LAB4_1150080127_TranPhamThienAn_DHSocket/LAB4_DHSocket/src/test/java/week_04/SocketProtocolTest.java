package week_04;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.InetAddress;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.security.KeyPair;
import java.security.PublicKey;
import java.util.List;
import java.util.ArrayList;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import static org.junit.jupiter.api.Assertions.*;

@Timeout(20)
class SocketProtocolTest {
 @Test
 void guiNhieuThongDiepTiengViet() throws Exception {
 truyen(List.of("Xin chào lab 4 !!", "Thông điệp thứ hai có dấu", "HELLO SOCKET"));
 }
 @Test
 void ketNoiMoiCoKhoaMoi() throws Exception {
 String first = truyen(List.of("Lần kết nối 1"));
 String second = truyen(List.of("Lần kết nối 2"));
 assertNotEquals(first, second);
 }
 private String truyen(List<String> messages) throws Exception {
 ExecutorService worker = Executors.newSingleThreadExecutor();
 try (ServerSocket listener = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))) {
 listener.setSoTimeout(5000);
 Future<String> received = worker.submit(() -> {
 try (Socket socket = listener.accept(); SocketProtocol.Channel ch = SocketProtocol.server(socket)) {
 socket.setSoTimeout(5000);
 List<String> actual = new ArrayList<>();
 for (int i = 0; i < messages.size(); i++) actual.add(ch.receive());
 assertEquals(messages, actual);
 return ch.keyFingerprint();
 }
 });
 try (Socket socket = new Socket("127.0.0.1", listener.getLocalPort()); SocketProtocol.Channel ch = SocketProtocol.client(socket)) {
 for (String message : messages) ch.send(message);
 assertEquals(ch.keyFingerprint(), received.get(10, TimeUnit.SECONDS));
 return ch.keyFingerprint();
 }
 } finally { worker.shutdownNow(); }
 }
 @Test
 void banMaBiSuaBiTuChoi() throws Exception {
 ExecutorService worker = Executors.newSingleThreadExecutor();
 try (ServerSocket listener = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))) {
 listener.setSoTimeout(5000);
 Future<String> received = worker.submit(() -> {
 try (Socket socket = listener.accept(); SocketProtocol.Channel ch = SocketProtocol.server(socket)) {
 socket.setSoTimeout(5000);
 return ch.receive();
 }
 });
 try (Socket socket = new Socket("127.0.0.1", listener.getLocalPort())) {
 socket.setSoTimeout(5000);
 DataInputStream in = new DataInputStream(socket.getInputStream());
 DataOutputStream out = new DataOutputStream(socket.getOutputStream());
 PublicKey serverKey = CryptoUtil.importPublicKey(CryptoUtil.fromBase64(in.readUTF()));
 KeyPair client = CryptoUtil.generateDhKeyPair(serverKey);
 out.writeUTF(CryptoUtil.toBase64(client.getPublic().getEncoded()));
 out.flush();
 byte[] key = CryptoUtil.deriveAesKey(CryptoUtil.sharedSecret(client.getPrivate(), serverKey));
 byte[] data = CryptoUtil.fromBase64(CryptoUtil.encryptAesGcm("Xin chào lab 4", key));
 data[data.length - 1] ^= 1; // sửa tag xác thực của bản mã gửi qua socket
 out.writeUTF(CryptoUtil.toBase64(data));
 out.flush();
 ExecutionException error = assertThrows(ExecutionException.class, () -> received.get(10, TimeUnit.SECONDS));
 assertInstanceOf(javax.crypto.AEADBadTagException.class, error.getCause());
 }
 } finally { worker.shutdownNow(); }
 }
}
