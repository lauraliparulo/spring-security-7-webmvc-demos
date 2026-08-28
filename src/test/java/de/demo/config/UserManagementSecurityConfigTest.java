package de.demo.config;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;

class UserManagementSecurityConfigTest {

    @Test
    void includesTheClientCertificateUser() {
        UserManagementSecurityConfig configuration = new UserManagementSecurityConfig();

        var userDetailsService = configuration
                .inMemoryUserDetailsService(PasswordEncoderFactories.createDelegatingPasswordEncoder());

        assertThat(userDetailsService.loadUserByUsername("lauralip").getUsername())
                .isEqualTo("lauralip");
    }
}