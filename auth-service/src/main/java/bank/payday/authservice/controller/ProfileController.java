package bank.payday.authservice.controller;

import bank.payday.authservice.model.UserProfile;
import bank.payday.authservice.repository.UserProfileRepository;
import bank.payday.authservice.web.UserProfileResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;

@RestController
@RequestMapping({"/auth/profile", "/api/auth/profile", "/api/v1/auth/profile"})
@RequiredArgsConstructor
public class ProfileController {

    private final UserProfileRepository userProfileRepository;

    @GetMapping("/me")
    @Transactional(readOnly = true)
    public ResponseEntity<UserProfileResponse> me(Authentication auth) {
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            return ResponseEntity.status(401).build();
        }
        return userProfileRepository.findByUser_Username(auth.getName())
                .map(this::mapToDto)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/{username}")
    @Transactional(readOnly = true)
    public ResponseEntity<UserProfileResponse> byUsername(@PathVariable String username) {
        return userProfileRepository.findByUser_Username(username)
                .map(this::mapToDto)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    private UserProfileResponse mapToDto(UserProfile p) {
        UserProfileResponse dto = new UserProfileResponse();
        dto.setUsername(p.getUser().getUsername()); // user artık join fetch ile yüklü
        // Email alanı yoksa atlamaya devam:
        // dto.setEmail(...);
        dto.setFirstName(p.getFirstName());
        dto.setLastName(p.getLastName());
        dto.setPhone(p.getPhone());
        dto.setGender(p.getGender());
        dto.setDob(p.getDob());
        return dto;
    }
}