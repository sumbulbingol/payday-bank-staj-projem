package bank.payday.authservice.repository;

import bank.payday.authservice.model.UserProfile;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserProfileRepository extends JpaRepository<UserProfile, Long> {

    // User ilişkisinin birlikte getirilmesi için join fetch:
    @EntityGraph(attributePaths = "user")
    Optional<UserProfile> findByUser_Id(Long userId);

    @EntityGraph(attributePaths = "user")
    Optional<UserProfile> findByUser_Username(String username);
}