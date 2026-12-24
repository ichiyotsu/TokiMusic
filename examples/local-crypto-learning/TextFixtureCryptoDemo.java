import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Arrays;
import javax.crypto.AEADBadTagException;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/** Local education only: encrypt our own short synthetic text and check authentication. */
public final class TextFixtureCryptoDemo {
    public static void main(String[] args) throws Exception {
        byte[] fixture = "TokiMusic developer fixture: ordinary text, no media".getBytes(StandardCharsets.UTF_8);
        KeyGenerator generator = KeyGenerator.getInstance("AES");
        generator.init(256);
        SecretKey key = generator.generateKey(); // fresh ephemeral key belonging to this demo
        byte[] nonce = new byte[12];
        new SecureRandom().nextBytes(nonce);
        Cipher encrypt = Cipher.getInstance("AES/GCM/NoPadding");
        encrypt.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(128, nonce));
        byte[] ciphertext = encrypt.doFinal(fixture);
        if (!Arrays.equals(fixture, recover(key, nonce, ciphertext))) throw new AssertionError("Roundtrip failed");
        System.out.println("PASS: own test data recovered after authentication");
        byte[] tampered = ciphertext.clone();
        tampered[0] ^= 1;
        try {
            recover(key, nonce, tampered);
            throw new AssertionError("Tampering was accepted");
        } catch (AEADBadTagException expected) {
            System.out.println("PASS: altered data was rejected");
        }
        try {
            recover(generator.generateKey(), nonce, ciphertext);
            throw new AssertionError("Wrong key was accepted");
        } catch (AEADBadTagException expected) {
            System.out.println("PASS: wrong key was rejected");
        }
    }
    private static byte[] recover(SecretKey key, byte[] nonce, byte[] ciphertext) throws Exception {
        Cipher decrypt = Cipher.getInstance("AES/GCM/NoPadding");
        decrypt.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(128, nonce));
        return decrypt.doFinal(ciphertext);
    }
}
