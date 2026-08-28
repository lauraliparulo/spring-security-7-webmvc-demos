package de.demo;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.crypto.password.Pbkdf2PasswordEncoder;

import de.demo.config.UserManagementSecurityConfig;

class UserManagementSecurityConfigTest {

    private final UserManagementSecurityConfig securityConfig = new UserManagementSecurityConfig();

    @Test
    void demoUsersUseSpringSecurityPbkdf2HmacSha512Credentials() {
        PasswordEncoder passwordEncoder = securityConfig.passwordEncoder();
        UserDetailsService users = securityConfig.inMemoryUserDetailsService(passwordEncoder);

        assertThat(passwordEncoder).isInstanceOf(Pbkdf2PasswordEncoder.class);
        assertThat(passwordEncoder.matches("password", users.loadUserByUsername("alice").getPassword())).isTrue();
        assertThat(passwordEncoder.matches("password", users.loadUserByUsername("bob").getPassword())).isTrue();
        assertThat(passwordEncoder.matches("password", users.loadUserByUsername("admin").getPassword())).isTrue();
        assertThat(passwordEncoder.matches("not-the-password", users.loadUserByUsername("alice").getPassword())).isFalse();
    }
}