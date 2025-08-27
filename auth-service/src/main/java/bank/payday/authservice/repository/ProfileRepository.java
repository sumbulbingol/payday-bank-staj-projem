package bank.payday.authservice.repository;

import bank.payday.authservice.model.Profile;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProfileRepository extends JpaRepository<Profile, Long> {
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByPhone(String phone);
}