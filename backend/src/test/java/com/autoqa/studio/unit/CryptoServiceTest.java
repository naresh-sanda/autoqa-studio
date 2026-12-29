package com.autoqa.studio.unit;

import com.autoqa.studio.common.CryptoService;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CryptoServiceTest {

    @Test
    void encryptAndDecryptRoundTrip() {
        CryptoService crypto = new CryptoService("test-master-key-for-aes-256-gcm");
        String secret = "sk-live-super-secret-api-key-999";

        CryptoService.EncryptedPayload encrypted = crypto.encrypt(secret);
        assertThat(encrypted.ciphertextB64()).isNotBlank().doesNotContain(secret);
        assertThat(encrypted.ivB64()).isNotBlank();

        String decrypted = crypto.decrypt(encrypted.ciphertextB64(), encrypted.ivB64());
        assertThat(decrypted).isEqualTo(secret);
    }

    @Test
    void encryptProducesUniqueIvPerCall() {
        CryptoService crypto = new CryptoService("test-master-key-for-aes-256-gcm");
        var first = crypto.encrypt("same-value");
        var second = crypto.encrypt("same-value");

        assertThat(first.ivB64()).isNotEqualTo(second.ivB64());
        assertThat(first.ciphertextB64()).isNotEqualTo(second.ciphertextB64());
    }

    @Test
    void decryptWithWrongMasterKeyFails() {
        CryptoService writer = new CryptoService("master-key-one");
        CryptoService reader = new CryptoService("master-key-two");
        var encrypted = writer.encrypt("top-secret");

        assertThatThrownBy(() -> reader.decrypt(encrypted.ciphertextB64(), encrypted.ivB64()))
                .isInstanceOf(IllegalStateException.class);
    }
}
