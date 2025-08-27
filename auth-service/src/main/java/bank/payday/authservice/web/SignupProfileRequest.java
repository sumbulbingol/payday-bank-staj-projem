package bank.payday.authservice.web;

import bank.payday.authservice.model.Gender;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.time.LocalDate;

@Data
public class SignupProfileRequest {

    // Opsiyonel: boş gelirse email local-part'tan üretilecek
    @Size(min = 3, max = 30)
    private String username;

    @NotBlank @Email
    private String email;

    @NotBlank @Size(max = 100)
    private String firstName;

    @NotBlank @Size(max = 100)
    private String lastName;

    @NotBlank
    @Pattern(regexp = "^\\+?[0-9]{10,15}$",
            message = "Phone must be digits (10-15), optional leading +")
    private String phone;

    @NotNull
    private Gender gender;

    @NotNull @Past
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate dob;

    @NotBlank
    @Pattern(regexp = "^[A-Za-z0-9]{6,}$",
            message = "Password must be at least 6 characters and contain only letters and digits")
    private String password;
}