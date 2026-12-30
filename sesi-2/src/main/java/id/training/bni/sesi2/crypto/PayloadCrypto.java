package id.training.bni.sesi2.crypto;

import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * An optional payload encryption example. The caller supplies a managed key
 * and agrees on the same authenticated context with the recipient.
 */
public final class PayloadCrypto {
    private static final int NONCE_BYTES = 12;
    private static final int TAG_BITS = 128;
    private final SecureRandom random = new SecureRandom();
    private final SecretKey key;

    public PayloadCrypto(SecretKey key) {
        this.key = key;
    }

    public Envelope encrypt(byte[] plaintext, byte[] context) throws GeneralSecurityException {
        byte[] nonce = new byte[NONCE_BYTES];
        random.nextBytes(nonce);
        var cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, nonce));
        cipher.updateAAD(context);
        return new Envelope(nonce, cipher.doFinal(plaintext));
    }

    public byte[] decrypt(Envelope envelope, byte[] context) throws GeneralSecurityException {
        byte[] nonce = envelope.nonce();
        byte[] ciphertext = envelope.ciphertext();
        if (nonce.length != NONCE_BYTES || ciphertext.length < TAG_BITS / Byte.SIZE) {
            throw new GeneralSecurityException("Envelope tidak valid.");
        }
        var cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, nonce));
        cipher.updateAAD(context);
        return cipher.doFinal(ciphertext);
    }

    public record Envelope(byte[] nonce, byte[] ciphertext) {
        public Envelope {
            nonce = nonce.clone();
            ciphertext = ciphertext.clone();
        }

        @Override
        public byte[] nonce() {
            return nonce.clone();
        }

        @Override
        public byte[] ciphertext() {
            return ciphertext.clone();
        }
    }
}
