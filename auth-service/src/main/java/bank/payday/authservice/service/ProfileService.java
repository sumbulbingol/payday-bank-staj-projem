package bank.payday.authservice.service;

import bank.payday.authservice.model.Profile;
import bank.payday.authservice.model.User;
import bank.payday.authservice.repository.ProfileRepository;
import bank.payday.authservice.repository.UserRepository;
import bank.payday.authservice.web.SignupProfileRequest;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;

@Service
@RequiredArgsConstructor
public class ProfileService {

    private final AuthService authService;
    private final UserRepository userRepository;
    private final ProfileRepository profileRepository;

    @Transactional
    public String signupWithProfile(SignupProfileRequest req) {
        // Email/phone benzersizliği
        if (profileRepository.existsByEmailIgnoreCase(req.getEmail())) {
            throw new IllegalArgumentException("Email already in use");
        }
        if (profileRepository.existsByPhone(req.getPhone())) {
            throw new IllegalArgumentException("Phone already in use");
        }

        // Username boşsa email local-part'tan türet
        String username = req.getUsername();
        if (username == null || username.isBlank()) {
            String local = req.getEmail().split("@")[0];
            username = local.replaceAll("[^A-Za-z0-9]", "");
            if (username.length() < 3) {
                username = "user" + System.currentTimeMillis();
            }
        }

        // Var olan kayıt akışını kullanarak kullanıcıyı oluştur (şifre politikası/duplicateler burada kontrol ediliyor)
        String token = authService.signup(username, req.getPassword());

        // Oluşan kullanıcıyı getir
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalStateException("User creation failed"));

        // Profili kaydet
        Profile profile = Profile.builder()
                .user(user)
                .firstName(req.getFirstName())
                .lastName(req.getLastName())
                .email(req.getEmail())
                .phone(req.getPhone())
                .gender(req.getGender())
                .dob(req.getDob())
                .createdAt(OffsetDateTime.now())
                .build();

        profileRepository.save(profile);
        return token;
    }
}