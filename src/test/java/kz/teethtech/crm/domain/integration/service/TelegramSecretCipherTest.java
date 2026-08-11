package kz.teethtech.crm.domain.integration.service;

import kz.teethtech.crm.domain.integration.exception.TelegramIntegrationException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TelegramSecretCipherTest {
    @Test
    void encryptsWithRandomIvAndDecrypts() {
        TelegramSecretCipher cipher = new TelegramSecretCipher("test-master-key-with-enough-entropy");
        String first = cipher.encrypt("123456:telegram-token");
        String second = cipher.encrypt("123456:telegram-token");

        assertThat(first).isNotEqualTo(second);
        assertThat(cipher.decrypt(first)).isEqualTo("123456:telegram-token");
        assertThat(first).doesNotContain("telegram-token");
    }

    @Test
    void refusesPersistenceWithoutMasterKey() {
        TelegramSecretCipher cipher = new TelegramSecretCipher("");
        assertThatThrownBy(() -> cipher.encrypt("secret"))
                .isInstanceOf(TelegramIntegrationException.class)
                .hasMessageContaining("TELEGRAM_SETTINGS_ENCRYPTION_KEY");
    }
}
