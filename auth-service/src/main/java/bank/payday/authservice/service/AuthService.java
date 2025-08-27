package bank.payday.authservice.service;

import bank.payday.authservice.model.User;
import bank.payday.authservice.model.UserProfile;
import bank.payday.authservice.model.OutboxEvent;
import bank.payday.authservice.model.OutboxStatus;
import bank.payday.authservice.repository.OutboxEventRepository;
import bank.payday.authservice.repository.UserProfileRepository;
import bank.payday.authservice.repository.UserRepository;
import bank.payday.authservice.web.SignupRequest;
import bank.payday.authservice.web.UsernameAlreadyExistsException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    // Outbox + JSON
    private final OutboxEventRepository outboxRepo;
    private final ObjectMapper objectMapper;

    /**
     * Basit kayıt: sadece username+password ile User oluşturur ve token üretir.
     * (Email/Profile yoksa da UserRegistered event'i minimal payload ile basar.)
     */
    @Transactional
    public String signup(String username, String rawPassword) {
        if (userRepository.existsByUsername(username)) {
            throw new UsernameAlreadyExistsException("Username already exists");
        }
        User user = User.builder()
                .username(username)
                .password(passwordEncoder.encode(rawPassword))
                .roles("ROLE_USER")
                .build();
        userRepository.save(user);

        // Outbox: UserRegistered (minimal)
        emitUserRegisteredEvent(user, null, null);

        return jwtService.generate(username);
    }

    /**
     * Tam kayıt (profile'lı): istekteki alanları profile'a yazar ve UserRegistered event'i basar.
     */
    @Transactional
    public String signup(SignupRequest req) {
        if (userRepository.existsByUsername(req.getUsername())) {
            throw new UsernameAlreadyExistsException("Username already exists");
        }

        // 1) User oluştur
        User user = User.builder()
                .username(req.getUsername())
                .password(passwordEncoder.encode(req.getPassword()))
                .roles("ROLE_USER")
                .build();
        userRepository.save(user);

        // 2) Profile oluştur ya da varsa al
        UserProfile profile = userProfileRepository.findByUser_Id(user.getId()).orElseGet(() -> {
            UserProfile p = new UserProfile();
            p.setUser(user);
            // Eğer UserProfile modelinizde email alanı yoksa setEmail çağrısını kullanmayın.
            // p.setEmail(req.getEmail());
            p.setFirstName(req.getFirstName());
            p.setLastName(req.getLastName());
            p.setPhone(req.getPhone());
            p.setGender(req.getGender());
            p.setDob(req.getDob());
            return userProfileRepository.save(p);
        });

        // 3) Outbox: UserRegistered (payload’ı zengin doldur)
        emitUserRegisteredEvent(user, profile, req.getEmail());

        // 4) JWT üret
        return jwtService.generate(user.getUsername());
    }

    @Transactional(readOnly = true)
    public String login(String username, String rawPassword) {
        var user = userRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("Invalid credentials"));
        if (!passwordEncoder.matches(rawPassword, user.getPassword())) {
            throw new IllegalArgumentException("Invalid credentials");
        }
        return jwtService.generate(username);
    }

    // ----------------- helpers -----------------

    /**
     * UserRegistered outbox event’i yaz. Email’i profile’dan okuyamıyorsak (modelde yoksa),
     * SignupRequest’ten gelen email’i kullanmak için parametre aldık.
     */
    private void emitUserRegisteredEvent(User user, UserProfile profile, String emailFromRequest) {
        try {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("userId", user.getId());
            payload.put("username", user.getUsername());

            // Email alanı profile modelinde yoksa sadece request’ten geleni koyarız.
            if (emailFromRequest != null && !emailFromRequest.isBlank()) {
                payload.put("email", emailFromRequest);
            }
            // İsim/soyisim/telefon/cinsiyet/dob gibi alanlar:
            if (profile != null) {
                if (profile.getFirstName() != null) payload.put("firstName", profile.getFirstName());
                if (profile.getLastName() != null)  payload.put("lastName",  profile.getLastName());
                if (profile.getPhone() != null)     payload.put("phone",     profile.getPhone());
                if (profile.getGender() != null)    payload.put("gender",    String.valueOf(profile.getGender()));
                if (profile.getDob() != null)       payload.put("dob",       String.valueOf(profile.getDob()));
                // profile.getEmail() varsa ve kullanmak isterseniz, modelde mevcutsa aşağıyı açabilirsiniz:
                // if (profile.getEmail() != null) payload.put("email", profile.getEmail());
            }

            OutboxEvent ev = new OutboxEvent();
            ev.setAggregateType("User");
            ev.setAggregateId(String.valueOf(user.getId()));
            ev.setEventType("UserRegistered");
            ev.setPayload(objectMapper.writeValueAsString(payload));
            ev.setStatus(OutboxStatus.NEW);

            outboxRepo.save(ev);
        } catch (Exception ignored) {
            // Outbox yazımında JSON serileştirme vb. bir sorun olursa ana akışı bozmayalım.
        }
    }
}