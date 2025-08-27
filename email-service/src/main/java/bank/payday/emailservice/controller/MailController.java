package bank.payday.emailservice.controller;

import bank.payday.emailservice.service.Mailer;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Validated
@RestController
@RequestMapping("/mail")
public class MailController {
    private final Mailer mailer;

    public MailController(Mailer mailer) { this.mailer = mailer; }

    @PostMapping("/send")
    public ResponseEntity<?> send(
            @RequestParam @Email @NotBlank String to,
            @RequestParam @NotBlank String subject,
            @RequestParam @NotBlank String body
    ) {
        mailer.safeSendOrLog(to, subject, body);
        return ResponseEntity.ok().build();
    }
}