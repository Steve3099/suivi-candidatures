package fr.suivicandidatures.mailbox;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Chiffre les mots de passe des boîtes mail (AES-GCM). Le hachage ne convient pas ici : l'API doit
 * retrouver le mot de passe pour se connecter. Chaque valeur est liée à son utilisateur : copiée sur
 * une autre ligne de la base, elle devient illisible.
 */
@Component
class PasswordCipher {

    private static final int IV_BYTES = 12;
    private static final int TAG_BITS = 128;

    private final SecureRandom random = new SecureRandom();
    private final SecretKeySpec key;

    PasswordCipher(@Value("${app.mailbox.encryption-key}") String secret) throws GeneralSecurityException {
        if (secret.length() < 32) {
            throw new IllegalStateException("MAIL_ENCRYPTION_KEY doit contenir au moins 32 caractères");
        }
        byte[] hash = MessageDigest.getInstance("SHA-256").digest(secret.getBytes(StandardCharsets.UTF_8));
        this.key = new SecretKeySpec(hash, "AES");
    }

    String encrypt(Long userId, String password) {
        byte[] iv = new byte[IV_BYTES];
        random.nextBytes(iv);
        try {
            byte[] encrypted = cipher(Cipher.ENCRYPT_MODE, userId, iv)
                    .doFinal(password.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(
                    ByteBuffer.allocate(iv.length + encrypted.length).put(iv).put(encrypted).array());
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Chiffrement impossible", e);
        }
    }

    /** Échoue si la clé a changé ou si la valeur a été modifiée. */
    String decrypt(Long userId, String encryptedPassword) throws GeneralSecurityException {
        byte[] bytes = Base64.getDecoder().decode(encryptedPassword);
        byte[] iv = Arrays.copyOf(bytes, IV_BYTES);
        byte[] password = cipher(Cipher.DECRYPT_MODE, userId, iv).doFinal(bytes, IV_BYTES, bytes.length - IV_BYTES);
        return new String(password, StandardCharsets.UTF_8);
    }

    private Cipher cipher(int mode, Long userId, byte[] iv) throws GeneralSecurityException {
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(mode, key, new GCMParameterSpec(TAG_BITS, iv));
        cipher.updateAAD(ByteBuffer.allocate(Long.BYTES).putLong(userId).array());
        return cipher;
    }
}
