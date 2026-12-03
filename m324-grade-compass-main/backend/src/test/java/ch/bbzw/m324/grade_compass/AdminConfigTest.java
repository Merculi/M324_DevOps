package ch.bbzw.m324.grade_compass;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class AdminConfigTest {

    @Test
    void requiresConfiguredCredentialsAndTheAdminUser() {
        String configuredPassword = UUID.randomUUID().toString();
        var config = new AdminConfig(configuredPassword);

        assertThat(config.isAdmin("admin", configuredPassword)).isTrue();
        assertThat(config.isAdmin("guest", configuredPassword)).isFalse();
        assertThat(config.isAdmin("admin", null)).isFalse();
        assertThat(new AdminConfig("").isAdmin("admin", "")).isFalse();
    }
}
