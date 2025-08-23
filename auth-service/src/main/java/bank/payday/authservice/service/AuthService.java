package bank.payday.authservice.service;

import bank.payday.authservice.model.User;
import bank.payday.authservice.repository.UserRepository;
import bank.payday.authservice.web.UsernameAlreadyExistsException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Transactional
    public String signup(String username, String rawPassword) {
        if (userRepository.existsByUsername(username)) {
            throw new UsernameAlreadyExistsException("Username already exists");
        }
        User entity = User.builder()
                .username(username)
                .password(passwordEncoder.encode(rawPassword))
                .roles("ROLE_USER")
                .build();
        userRepository.save(entity);
        return jwtService.generateToken(username);
    }

    @Transactional(readOnly = true)
    public String login(String username, String rawPassword) {
        var user = userRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("Invalid credentials"));
        if (!passwordEncoder.matches(rawPassword, user.getPassword())) {
            throw new IllegalArgumentException("Invalid credentials");
        }
        return jwtService.generateToken(username);
    }
}