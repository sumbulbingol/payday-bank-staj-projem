package bank.payday.emailservice.controller;

import bank.payday.emailservice.dto.MailDto;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/email")
@RequiredArgsConstructor
@Validated
public class MailController {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.from}")
    private String from;

    @PostMapping("/send")
    public ResponseEntity<?> send(@RequestBody @Validated MailDto dto) {
        try {
            SimpleMailMessage msg = new SimpleMailMessage();
            msg.setFrom(from);                  // Gmail çoğu zaman username'i from kabul eder
            msg.setTo(dto.getTo());
            msg.setSubject(dto.getSubject());
            msg.setText(dto.getBody());
            mailSender.send(msg);

            return ResponseEntity.ok(Map.of("status", "OK", "to", dto.getTo()));
        } catch (Exception ex) {
            ex.printStackTrace();
            return ResponseEntity.status(500)
                    .body(Map.of("error", ex.getClass().getSimpleName(), "message", ex.getMessage()));
        }
    }
}