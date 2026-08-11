package kz.teethtech.crm.domain.integration.service;

import kz.teethtech.crm.domain.integration.exception.TelegramIntegrationException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;

@Component
public class TelegramSecretCipher {
    private static final SecureRandom RANDOM = new SecureRandom();
    private final byte[] key;

    public TelegramSecretCipher(@Value("${app.integrations.telegram.encryption-key:}") String encryptionKey) {
        if (encryptionKey == null || encryptionKey.isBlank()) this.key = null;
        else {
            try { this.key = MessageDigest.getInstance("SHA-256").digest(encryptionKey.getBytes(StandardCharsets.UTF_8)); }
            catch (Exception e) { throw new IllegalStateException(e); }
        }
    }

    public String encrypt(String value) {
        requireKey();
        try {
            byte[] iv = new byte[12]; RANDOM.nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, iv));
            byte[] encrypted = cipher.doFinal(value.getBytes(StandardCharsets.UTF_8));
            byte[] result = Arrays.copyOf(iv, iv.length + encrypted.length);
            System.arraycopy(encrypted, 0, result, iv.length, encrypted.length);
            return Base64.getEncoder().encodeToString(result);
        } catch (Exception e) { throw new TelegramIntegrationException("Не удалось зашифровать Telegram-секрет", e); }
    }

    public String decrypt(String value) {
        if (value == null || value.isBlank()) return null;
        requireKey();
        try {
            byte[] input = Base64.getDecoder().decode(value);
            byte[] iv = Arrays.copyOfRange(input, 0, 12);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, iv));
            return new String(cipher.doFinal(input, 12, input.length - 12), StandardCharsets.UTF_8);
        } catch (Exception e) { throw new TelegramIntegrationException("Не удалось расшифровать Telegram-секрет. Проверьте ключ шифрования", e); }
    }

    private void requireKey() {
        if (key == null) throw new TelegramIntegrationException("TELEGRAM_SETTINGS_ENCRYPTION_KEY не настроен");
    }
}
