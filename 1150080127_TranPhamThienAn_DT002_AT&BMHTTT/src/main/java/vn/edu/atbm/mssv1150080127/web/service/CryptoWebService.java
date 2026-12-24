package vn.edu.atbm.mssv1150080127.web.service;

import vn.edu.atbm.mssv1150080127.crypto.*;
import vn.edu.atbm.mssv1150080127.util.ReferenceChecks;
import java.security.*;
import java.security.cert.CertificateFactory;
import java.security.interfaces.RSAKey;
import java.nio.file.*;
import java.io.ByteArrayInputStream;
import java.util.*;

/** One trusted local endpoint per person. Peers are trusted only after fingerprint confirmation. */
public final class CryptoWebService {
    private static final CryptoWebService INSTANCE = new CryptoWebService();
    private final Map<String,CachedFile> files = new LinkedHashMap<>();
    private PrivateKey alicePrivate, bobPrivate;
    private PublicKey alicePublic, bobPublic;
    private String role;
    private static final long TTL = 5 * 60 * 1000L;
    private static final long CACHE_LIMIT = 64L * 1024 * 1024;
    public record CachedFile(String filename, byte[] data, long expires) {}
    private CryptoWebService() {}
    public static CryptoWebService getInstance() { return INSTANCE; }

    public synchronized void initialize() throws Exception {
        if (role != null) return;
        String selected = System.getProperty("demo.role", "combined");
        if (!Set.of("combined", "sender", "receiver").contains(selected)) throw new IllegalArgumentException("Invalid role");
        // Never open the other person's private keystore, even if a file happens to exist.
        if (!selected.equals("receiver")) {
            alicePublic = LocalIdentity.publicKey("alice");
            alicePrivate = LocalIdentity.privateKey("alice");
            LocalIdentity.checkPair("alice", alicePrivate, alicePublic);
        } else if (Files.exists(LocalIdentity.directory().resolve("alice.cer"))) alicePublic = LocalIdentity.publicKey("alice");
        if (!selected.equals("sender")) {
            bobPublic = LocalIdentity.publicKey("bob");
            bobPrivate = LocalIdentity.privateKey("bob");
            LocalIdentity.checkPair("bob", bobPrivate, bobPublic);
        } else if (Files.exists(LocalIdentity.directory().resolve("bob.cer"))) bobPublic = LocalIdentity.publicKey("bob");
        role = selected;
    }

    public synchronized Map<String,Object> status() throws Exception {
        initialize();
        Map<String,Object> out = new LinkedHashMap<>();
        out.put("success", true); out.put("role", role);
        out.put("identity", role.equals("receiver") ? "Bob" : role.equals("sender") ? "Alice" : "Alice & Bob");
        out.put("mode", "Separate local endpoints; file transfer; signed SSP2");
        out.put("aliceFingerprint", alicePublic == null ? "" : LocalIdentity.fingerprint(alicePublic));
        out.put("bobFingerprint", bobPublic == null ? "" : LocalIdentity.fingerprint(bobPublic));
        out.put("peerTrusted", alicePublic != null && bobPublic != null);
        out.put("hasAlicePrivateKey", alicePrivate != null); out.put("hasBobPrivateKey", bobPrivate != null);
        out.put("aliceUrl", "http://127.0.0.1:" + System.getProperty("demo.alice.port", "8081"));
        out.put("bobUrl", "http://127.0.0.1:" + System.getProperty("demo.bob.port", "8082"));
        out.put("signature", "RSA-PSS SHA-256, MGF1-SHA-256, salt32"); out.put("cacheTtlSeconds", 300);
        return out;
    }

    public synchronized byte[] ownCertificate() throws Exception {
        initialize();
        return Files.readAllBytes(LocalIdentity.directory().resolve(role.equals("receiver") ? "bob.cer" : "alice.cer"));
    }

    public synchronized Map<String,Object> trustPeer(byte[] certificate, String expected) throws Exception {
        initialize();
        if (role.equals("combined")) throw new SecurityException("Use isolated roles to import peer certificates");
        String normalized = expected.replace(":", "").replace(" ", "").toUpperCase(Locale.ROOT);
        if (!normalized.matches("[0-9A-F]{64}")) throw new IllegalArgumentException("Confirm the full SHA-256 public-key fingerprint");
        if (certificate.length > 32768) throw new IllegalArgumentException("Certificate too large");
        PublicKey peer = CertificateFactory.getInstance("X.509").generateCertificate(new ByteArrayInputStream(certificate)).getPublicKey();
        if (!(peer instanceof RSAKey rsa) || rsa.getModulus().bitLength() != 2048) throw new InvalidKeyException("Demo SSP2 requires RSA-2048");
        String actual = LocalIdentity.fingerprint(peer).replace(":", "");
        if (!MessageDigest.isEqual(normalized.getBytes(java.nio.charset.StandardCharsets.US_ASCII), actual.getBytes(java.nio.charset.StandardCharsets.US_ASCII)))
            throw new SecurityException("Fingerprint mismatch; public key not imported");
        String peerName = role.equals("sender") ? "bob" : "alice";
        PublicKey previous = role.equals("sender") ? bobPublic : alicePublic;
        if (previous != null && !Arrays.equals(previous.getEncoded(), peer.getEncoded()))
            throw new SecurityException("Peer already pinned; key rotation requires explicit offline provisioning and restart");
        Path destination = LocalIdentity.directory().resolve(peerName + ".cer");
        Path temporary = Files.createTempFile(LocalIdentity.directory(), "peer-", ".tmp");
        try {
            Files.write(temporary, certificate);
            Files.move(temporary, destination, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally { Files.deleteIfExists(temporary); }
        if (role.equals("sender")) bobPublic = peer; else alicePublic = peer;
        return Map.of("success", true, "peer", peerName, "fingerprint", LocalIdentity.fingerprint(peer));
    }

    private synchronized void purge() {
        var it = files.values().iterator(); long now = System.currentTimeMillis();
        while (it.hasNext()) { var f = it.next(); if (f.expires() <= now) { Arrays.fill(f.data(), (byte)0); it.remove(); } }
    }
    public synchronized CachedFile getCachedFile(String id) { purge(); var f = files.get(id); return f == null ? null : new CachedFile(f.filename(), f.data().clone(), f.expires()); }
    public synchronized void clearCache() { for (var f : files.values()) Arrays.fill(f.data(), (byte)0); files.clear(); }
    private synchronized String cache(String name, byte[] bytes) {
        purge(); long total = files.values().stream().mapToLong(f -> f.data().length).sum();
        if (bytes.length > CACHE_LIMIT) throw new IllegalArgumentException("Artifact exceeds cache limit");
        while (!files.isEmpty() && (files.size() >= 20 || total + bytes.length > CACHE_LIMIT)) {
            var f = files.remove(files.keySet().iterator().next()); total -= f.data().length; Arrays.fill(f.data(), (byte)0);
        }
        String id = UUID.randomUUID().toString(); files.put(id, new CachedFile(name, bytes, System.currentTimeMillis() + TTL)); return id;
    }
    private static String sha256(byte[] data) throws Exception { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data)); }
    private static double ms(long start, long end) { return (end - start) / 1e6; }

    public Map<String,Object> encryptFile(byte[] data, String name, boolean gzip) throws Exception {
        return encryptFile(data, name, gzip, PayloadCipher.AES_GCM);
    }

    public Map<String,Object> encryptFile(byte[] data, String name, boolean gzip, PayloadCipher payloadCipher) throws Exception {
        initialize(); if (alicePrivate == null) throw new SecurityException("Receiver cannot sign as Alice");
        PublicKey recipient; synchronized(this) { recipient = bobPublic; }
        if (recipient == null) throw new SecurityException("Import and confirm Bob public key first");
        if (name.length() > 240 || name.isBlank() || name.chars().anyMatch(c -> c < 32 || c == 127) || name.contains("/") || name.contains("\\"))
            throw new IllegalArgumentException("Use a plain filename, at most 240 characters");
        long start = System.nanoTime(); byte[] inner = SecurePackageEngine.pack(data, name, recipient, gzip, payloadCipher);
        long packed = System.nanoTime(); byte[] pkg = SignedPackage.sign(inner, alicePrivate); long signed = System.nanoTime();
        String id = cache(name + ".signed.secpkg", pkg);
        Map<String,Object> out = new LinkedHashMap<>();
        out.put("success", true); out.put("fileId", id); out.put("originalSize", data.length); out.put("packageSize", pkg.length);
        out.put("elapsedMs", ms(start,signed)); out.put("packMs", ms(start,packed)); out.put("signMs", ms(packed,signed));
        out.put("plaintextSha256", sha256(data)); out.put("packageSha256", sha256(pkg)); out.put("gzip", gzip);
        out.put("payloadCipher", payloadCipher.name()); out.put("signature", "Alice RSA-PSS"); out.put("downloadUrl", "/api/download?id=" + id);
        out.put("steps", List.of("Sinh khóa phiên 256 bit và nonce 96 bit mới", "RSA-OAEP bọc khóa phiên bằng public key Bob", payloadCipher.displayName() + " mã hóa, xác thực header và nội dung", "Private key Alice ký toàn bộ gói bằng RSA-PSS"));
        return out;
    }

    public Map<String,Object> verifyFile(byte[] pkg) throws Exception {
        initialize(); if (bobPrivate == null) throw new SecurityException("Only receiver verifies incoming packages");
        PublicKey signer; synchronized(this) { signer = alicePublic; }
        if (signer == null) throw new SecurityException("Import and confirm Alice public key first");
        long start = System.nanoTime(); byte[] inner = SignedPackage.verify(pkg, signer); long end = System.nanoTime();
        return Map.of("success", true, "senderVerified", true, "senderFingerprint", LocalIdentity.fingerprint(signer),
            "verifyMs", ms(start,end), "innerSize", inner.length, "packageSha256", sha256(pkg),
            "notice", "Chữ ký hợp lệ theo khóa Alice đã tin cậy; chưa giải mã, chưa kiểm tra tag AEAD.");
    }
    public Map<String,Object> decryptFile(byte[] pkg) throws Exception {
        initialize(); if (bobPrivate == null) throw new SecurityException("Sender has no Bob private key");
        PublicKey signer; synchronized(this) { signer = alicePublic; }
        if (signer == null) throw new SecurityException("Import Alice public key first");
        long start = System.nanoTime(); byte[] inner = SignedPackage.verify(pkg, signer); long verified = System.nanoTime();
        var result = SecurePackageEngine.unpack(inner, bobPrivate); long decrypted = System.nanoTime();
        String id = cache(result.getOriginalFilename(), result.getPlainData());
        Map<String,Object> out = new LinkedHashMap<>();
        out.put("success", true); out.put("originalFilename", result.getOriginalFilename()); out.put("originalSize", result.getPlainData().length);
        out.put("elapsedMs", ms(start,decrypted)); out.put("verifyMs", ms(start,verified)); out.put("unpackMs", ms(verified,decrypted));
        out.put("senderVerified", true); out.put("senderFingerprint", LocalIdentity.fingerprint(signer));
        out.put("plaintextSha256", sha256(result.getPlainData())); out.put("gzip", result.isCompressed());
        out.put("payloadCipher", result.getPayloadCipher());
        out.put("notice", "Chữ ký không bảo đảm tệp sạch mã độc; chưa có chống replay."); out.put("downloadUrl", "/api/download?id=" + id);
        out.put("steps", List.of("Public key Alice xác minh RSA-PSS", "Private key Bob giải bọc khóa phiên bằng RSA-OAEP", result.getPayloadCipher() + " kiểm tra tag và AAD trước khi trả dữ liệu", "Giải nén nếu cần, phục hồi tệp và tính SHA-256"));
        return out;
    }
    public Map<String,Object> decryptUnauthorized(byte[] pkg) throws Exception {
        initialize(); if (bobPrivate == null) throw new SecurityException("Receiver required");
        if (alicePublic == null) throw new SecurityException("Trust Alice first");
        byte[] inner = SignedPackage.verify(pkg, alicePublic); var other = RsaKeyManager.generateKeyPair(2048);
        try { SecurePackageEngine.unpack(inner, other.getPrivate()); return Map.of("success", false, "error", "Unexpected acceptance"); }
        catch (Exception e) { return Map.of("success", true, "rejected", true, "reason", "Wrong recipient key rejected"); }
    }
    public Map<String,Object> runNistValidation() { try { return ReferenceChecks.run(); } catch(Exception e) { throw new IllegalStateException("Cannot load reference data",e); } }
}
