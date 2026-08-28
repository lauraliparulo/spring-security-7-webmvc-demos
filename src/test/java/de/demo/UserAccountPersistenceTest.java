package de.demo;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import de.demo.entity.user.UserAccount;
import de.demo.repo.UserAccountRepository;
import de.demo.totp.GoogleTOTPService;

@DataJpaTest
class UserAccountPersistenceTest {

    @Autowired
    private UserAccountRepository userAccountRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void persistsAuthenticatorSecretForUseAfterApplicationRestart() {
        userAccountRepository.saveAndFlush(new UserAccount("alice", "encoded-password", "ROLE_USER"));
        GoogleTOTPService firstApplicationInstance = new GoogleTOTPService(userAccountRepository);

        String generatedSecret = firstApplicationInstance.generateSecret("alice");
        entityManager.clear();

        GoogleTOTPService restartedApplicationInstance = new GoogleTOTPService(userAccountRepository);

        assertThat(restartedApplicationInstance.getSecret("alice")).isEqualTo(generatedSecret);
    }
}