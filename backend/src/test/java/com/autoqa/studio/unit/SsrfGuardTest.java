package com.autoqa.studio.unit;

import com.autoqa.studio.common.SsrfGuard;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SsrfGuardTest {

    @Test
    void blocksCloudMetadataAndLoopbackByDefault() {
        SsrfGuard guard = new SsrfGuard(false, "");

        assertThatThrownBy(() -> guard.validateUrl("http://169.254.169.254/latest/meta-data/"))
                .isInstanceOf(SsrfGuard.SsrfBlockedException.class);
        assertThatThrownBy(() -> guard.validateUrl("http://127.0.0.1:8080/admin"))
                .isInstanceOf(SsrfGuard.SsrfBlockedException.class);
        assertThatThrownBy(() -> guard.validateUrl("file:///etc/passwd"))
                .isInstanceOf(SsrfGuard.SsrfBlockedException.class);
    }

    @Test
    void allowsExplicitlyAllowlistedHost() {
        SsrfGuard guard = new SsrfGuard(false, "localhost,internal.corp.local");

        assertThatCode(() -> guard.validateUrl("http://localhost:3000/login"))
                .doesNotThrowAnyException();
    }
}
