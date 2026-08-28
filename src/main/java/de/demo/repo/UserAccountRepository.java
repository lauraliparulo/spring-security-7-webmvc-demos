package de.demo.repo;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import de.demo.entity.user.UserAccount;

public interface UserAccountRepository extends JpaRepository<UserAccount, Long> {
	
	Optional<UserAccount> findByUsername(String username);

}
	