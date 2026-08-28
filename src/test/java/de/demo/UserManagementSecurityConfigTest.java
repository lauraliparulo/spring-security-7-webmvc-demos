package de.demo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.crypto.password.Pbkdf2PasswordEncoder;

import de.demo.config.UserManagementSecurityConfig;
import de.demo.entity.user.UserAccount;
import de.demo.repo.UserAccountRepository;

@ExtendWith(MockitoExtension.class)
class UserManagementSecurityConfigTest {

    private final UserManagementSecurityConfig securityConfig = new UserManagementSecurityConfig();

    @Mock
    private UserAccountRepository userAccountRepository;

    @Test
    void loadsRegisteredUserWithSpringSecurityPbkdf2HmacSha512Credentials() {
        PasswordEncoder passwordEncoder = securityConfig.passwordEncoder();
        UserAccount user = new UserAccount("alice", passwordEncoder.encode("password"), "ROLE_USER");
        when(userAccountRepository.findByUsername("alice")).thenReturn(java.util.Optional.of(user));
        UserDetailsService users = securityConfig.userDetailsService(userAccountRepository);

        assertThat(passwordEncoder).isInstanceOf(Pbkdf2PasswordEncoder.class);
        assertThat(passwordEncoder.matches("password", users.loadUserByUsername("alice").getPassword())).isTrue();
        assertThat(passwordEncoder.matches("not-the-password", users.loadUserByUsername("alice").getPassword())).isFalse();
    }

    @Test
    void rejectsUnknownUsers() {
        UserDetailsService users = securityConfig.userDetailsService(userAccountRepository);

        assertThatThrownBy(() -> users.loadUserByUsername("unknown"))
                .isInstanceOf(UsernameNotFoundException.class)
                .hasMessage("Unknown user: unknown");
    }
}