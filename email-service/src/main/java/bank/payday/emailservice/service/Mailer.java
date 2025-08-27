package bank.payday.emailservice.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.lang.Nullable;
import org.springframework.mail.MailSender;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.stereotype.Component;

@Component
public class Mailer {
    private static final Logger log = LoggerFactory.getLogger(Mailer.class);

    private final MailSender sender;
    private final String from;
    private final String fallbackTo;

    public Mailer(
            MailSender sender,
            @Value("${spring.mail.from:${spring.mail.username:noreply@payday.local}}") String from,
            @Value("${mail.fallback-to:${spring.mail.username:noreply@payday.local}}") String fallbackTo
    ) {
        this.sender = sender;
        this.from = from;
        this.fallbackTo = fallbackTo;
    }

    public void send(String to, String subject, String body) {
        SimpleMailMessage m = new SimpleMailMessage();
        m.setFrom(from);
        m.setTo(to);
        m.setSubject(subject);
        m.setText(body);
        sender.send(m);
        log.info("Mail sent to {} :: {}", to, subject);
    }

    public void safeSendOrLog(@Nullable String to, String subject, String body) {
        String target = (to == null || to.isBlank()) ? fallbackTo : to;
        try {
            send(target, subject, body);
        } catch (Exception e) {
            log.warn("SMTP send failed; logging mail. to={} subject={} body={}", target, subject, body);
        }
    }
}