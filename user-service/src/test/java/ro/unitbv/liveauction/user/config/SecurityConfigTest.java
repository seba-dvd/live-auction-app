package ro.unitbv.liveauction.user.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class SecurityConfigTest {

    @Test
    void jwtSecretShorterThan32BytesStopsTheStartup() {
        assertThatThrownBy(() -> new SecurityConfig().jwtEncoder("too-short"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("32 bytes");
    }

    @Test
    void jwtSecretOf32BytesIsAccepted() {
        assertThat(new SecurityConfig().jwtEncoder("x".repeat(32))).isNotNull();
    }
}
