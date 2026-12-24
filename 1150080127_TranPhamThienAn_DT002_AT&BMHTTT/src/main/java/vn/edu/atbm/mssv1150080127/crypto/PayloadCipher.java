package vn.edu.atbm.mssv1150080127.crypto;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/** Both payload ciphers use a fresh 256-bit key, a 96-bit nonce and a 128-bit tag.
 * Package version 1 remains AES-GCM; version 2 identifies ChaCha20-Poly1305.
 * The version byte is authenticated in AAD and in the signed envelope.
 */
public enum PayloadCipher {
    AES_GCM("AES-256-GCM", (byte) 1),
    CHACHA20_POLY1305("ChaCha20-Poly1305", (byte) 2);

    private final String displayName;
    private final byte packageVersion;
    PayloadCipher(String displayName, byte packageVersion) {
        this.displayName = displayName;
        this.packageVersion = packageVersion;
    }
    public String displayName() { return displayName; }
    public byte packageVersion() { return packageVersion; }

    public static PayloadCipher fromVersion(byte version) {
        for (var cipher : values()) if (cipher.packageVersion == version) return cipher;
        throw new SecurityException("Unsupported package version");
    }

    public static PayloadCipher fromId(String id) {
        return switch (id) {
            case "AES_GCM" -> AES_GCM;
            case "CHACHA20_POLY1305" -> CHACHA20_POLY1305;
            default -> throw new IllegalArgumentException("Unsupported payload cipher");
        };
    }

    public byte[] encrypt(byte[] key, byte[] nonce, byte[] aad, byte[] plain) throws Exception {
        return process(Cipher.ENCRYPT_MODE, key, nonce, aad, plain);
    }
    public byte[] decrypt(byte[] key, byte[] nonce, byte[] aad, byte[] encrypted) throws Exception {
        return process(Cipher.DECRYPT_MODE, key, nonce, aad, encrypted);
    }
    private byte[] process(int mode, byte[] key, byte[] nonce, byte[] aad, byte[] input) throws Exception {
        if (key.length != 32 || nonce.length != 12) throw new IllegalArgumentException("Key32 and nonce12 required");
        if (this == AES_GCM) return mode == Cipher.ENCRYPT_MODE
                ? AesGcm.encrypt(key, nonce, aad, input) : AesGcm.decrypt(key, nonce, aad, input);
        // JCA's ChaCha20-Poly1305 requires IvParameterSpec, not ChaCha20ParameterSpec.
        Cipher cipher = Cipher.getInstance("ChaCha20-Poly1305");
        cipher.init(mode, new SecretKeySpec(key, "ChaCha20"), new IvParameterSpec(nonce));
        if (aad != null) cipher.updateAAD(aad);
        return cipher.doFinal(input);
    }
}
