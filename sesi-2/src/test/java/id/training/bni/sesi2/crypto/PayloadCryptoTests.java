package id.training.bni.sesi2.crypto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import javax.crypto.AEADBadTagException;
import javax.crypto.KeyGenerator;

import org.junit.jupiter.api.Test;

class PayloadCryptoTests {
    @Test
    void encryptsAJsonDocumentAndVerifiesItsContext() throws Exception {
        var generator = KeyGenerator.getInstance("AES");
        generator.init(256);
        var crypto = new PayloadCrypto(generator.generateKey());
        byte[] json = "{\"activity\":\"Laporan\",\"startDate\":\"2030-01-01\"}".getBytes(StandardCharsets.UTF_8);
        byte[] context = "todo/request/v1".getBytes(StandardCharsets.UTF_8);
        var envelope = crypto.encrypt(json, context);

        assertThat(envelope.nonce()).hasSize(12);
        assertThat(crypto.encrypt(json, context).nonce()).isNotEqualTo(envelope.nonce());
        assertThat(crypto.decrypt(envelope, context)).containsExactly(json);
        assertThatThrownBy(() -> crypto.decrypt(envelope, "todo/response/v1".getBytes(StandardCharsets.UTF_8)))
            .isInstanceOf(AEADBadTagException.class);
    }
}
