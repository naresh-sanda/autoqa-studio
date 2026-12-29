package com.autoqa.studio.unit;

import com.autoqa.studio.execution.multimodal.TotpGenerator;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TotpGeneratorTest {

    @Test
    void generatesDeterministicRfc6238SixDigitCode() {
        TotpGenerator generator = new TotpGenerator();
        // RFC 6238 test secret "12345678901234567890" in Base32
        String code = generator.generateCodeAt("GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ", 59L);
        assertThat(code).hasSize(6).isEqualTo("287082");
    }
}
