package bank.payday.emailservice.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class OutboxPoller {
    private static final Logger log = LoggerFactory.getLogger(OutboxPoller.class);

    private final JdbcTemplate authJdbc;
    private final JdbcTemplate txJdbc;
    private final Mailer mailer;
    private final AccountClient accountClient;
    private final AuthClient authClient;
    private final ObjectMapper om = new ObjectMapper();
    private final int batchSize;
    private final String defaultTo;

    public OutboxPoller(
            @Qualifier("authJdbc") JdbcTemplate authJdbc,
            @Qualifier("txJdbc") JdbcTemplate txJdbc,
            Mailer mailer,
            AccountClient accountClient,
            AuthClient authClient,
            @Value("${email.poll.batch.size:50}") int batchSize,
            @Value("${mail.default-to:${spring.mail.username}}") String defaultTo
    ) {
        this.authJdbc = authJdbc;
        this.txJdbc = txJdbc;
        this.mailer = mailer;
        this.accountClient = accountClient;
        this.authClient = authClient;
        this.batchSize = batchSize;
        this.defaultTo = defaultTo;
    }

    @Scheduled(fixedDelayString = "${email.poll.interval.ms:2000}")
    public void pollBoth() {
        try { pollAuthEvents(); } catch (Exception e) { log.error("pollAuthEvents error", e); }
        try { pollTxEvents(); } catch (Exception e) { log.error("pollTxEvents error", e); }
    }

    // -------- AUTH: UserRegistered ----------
    void pollAuthEvents() {
        List<OutboxRow> rows = authJdbc.query(
                "SELECT id, event_type, payload FROM outbox_events WHERE status='NEW' ORDER BY created_at ASC LIMIT ?",
                (rs, i) -> new OutboxRow(
                        UUID.fromString(rs.getString("id")),
                        rs.getString("event_type"),
                        rs.getString("payload")
                ),
                batchSize
        );

        for (OutboxRow r : rows) {
            try {
                if ("UserRegistered".equals(r.eventType())) {
                    JsonNode p = om.readTree(r.payload());

                    String email    = val(p, "email");
                    String first    = val(p, "firstName");
                    String last     = val(p, "lastName");
                    String username = val(p, "username");
                    String gender   = val(p, "gender");
                    String dob      = val(p, "dob");
                    String phone    = val(p, "phone");

                    String subject = "Welcome to Payday Bank";
                    String body = """
                            Hello %s %s,

                            Your registration is complete.

                            Username : %s
                            Gender   : %s
                            DOB      : %s
                            Phone    : %s

                            Have a great day!
                            """.formatted(first, last, username, gender, dob, phone);

                    String to = (email == null || email.isBlank()) ? defaultTo : email;
                    mailer.safeSendOrLog(to, subject, body);
                }

                markSent(authJdbc, r.id());
            } catch (Exception ex) {
                log.warn("auth outbox processing failed id={}", r.id(), ex);
                markFailed(authJdbc, r.id());
            }
        }
    }

    // -------- TX: TransferPerformed ----------
    void pollTxEvents() {
        List<OutboxRow> rows = txJdbc.query(
                "SELECT id, event_type, payload FROM outbox_events WHERE status='NEW' ORDER BY created_at ASC LIMIT ?",
                (rs, i) -> new OutboxRow(
                        UUID.fromString(rs.getString("id")),
                        rs.getString("event_type"),
                        rs.getString("payload")
                ),
                batchSize
        );

        for (OutboxRow r : rows) {
            try {
                if ("TransferPerformed".equals(r.eventType())) {
                    JsonNode p = om.readTree(r.payload());
                    long fromId   = p.path("fromAccountId").asLong();
                    long toId     = p.path("toAccountId").asLong();
                    String amount = p.path("amount").asText();

                    String fromNo = "N/A", toNo = "N/A";
                    String toCurrency = "";
                    Long fromUserId = null;

                    try {
                        var fromAcc = accountClient.getAccount(fromId);
                        var toAcc   = accountClient.getAccount(toId);
                        fromNo = fromAcc.accountNo() != null ? fromAcc.accountNo() : "N/A";
                        toNo   = toAcc.accountNo()   != null ? toAcc.accountNo()   : "N/A";
                        toCurrency = toAcc.currency() != null ? toAcc.currency() : "";
                        fromUserId = fromAcc.userId();
                    } catch (Exception fetch) {
                        log.warn("Account fetch failed for email content: {}", fetch.toString());
                    }

                    String toEmail = null;
                    if (fromUserId != null) {
                        try {
                            var profile = authClient.getUserProfile(fromUserId);
                            toEmail = profile.email();
                        } catch (Exception e) {
                            log.warn("Auth profile fetch failed for userId={}: {}", fromUserId, e.toString());
                        }
                    }

                    String subject = "Transfer Completed";
                    String body = """
                            Your transfer has been completed.

                            From Account : %s (id: %d)
                            To Account   : %s (id: %d)
                            Amount       : %s %s

                            Regards,
                            Payday Bank
                            """.formatted(fromNo, fromId, toNo, toId, amount, toCurrency);

                    String to = (toEmail == null || toEmail.isBlank()) ? defaultTo : toEmail;
                    mailer.safeSendOrLog(to, subject, body);
                }

                markSent(txJdbc, r.id());
            } catch (Exception ex) {
                log.warn("tx outbox processing failed id={}", r.id(), ex);
                markFailed(txJdbc, r.id());
            }
        }
    }

    private static String val(JsonNode n, String f) {
        return n.hasNonNull(f) ? n.get(f).asText() : "";
    }

    private void markSent(JdbcTemplate jt, UUID id) {
        jt.update("UPDATE outbox_events SET status='SENT', last_attempt_at=?, attempt_count=attempt_count+1 WHERE id=?",
                LocalDateTime.now(), id);
    }

    private void markFailed(JdbcTemplate jt, UUID id) {
        jt.update("UPDATE outbox_events SET status='FAILED', last_attempt_at=?, attempt_count=attempt_count+1 WHERE id=?",
                LocalDateTime.now(), id);
    }

    record OutboxRow(UUID id, String eventType, String payload) { }
}