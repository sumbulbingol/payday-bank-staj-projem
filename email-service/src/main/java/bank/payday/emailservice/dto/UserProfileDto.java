package bank.payday.emailservice.dto;

public record UserProfileDto(
        Long userId,
        String email,
        String firstName,
        String lastName
) {}