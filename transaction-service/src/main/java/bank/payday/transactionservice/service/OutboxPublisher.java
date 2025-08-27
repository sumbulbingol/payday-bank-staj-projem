package bank.payday.transactionservice.service;

import bank.payday.transactionservice.model.OutboxEvent;
import bank.payday.transactionservice.model.OutboxStatus;
import bank.payday.transactionservice.repository.OutboxEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Component
public class OutboxPublisher {

    private static final Logger log = LoggerFactory.getLogger(OutboxPublisher.class);
    private final OutboxEventRepository outboxRepo;

    public OutboxPublisher(OutboxEventRepository outboxRepo) {
        this.outboxRepo = outboxRepo;
    }

    /**
     * Skeleton publisher: NEW event'leri "publish edildi" kabul edip SENT’e çevirir.
     * Gerçekte burada Kafka/RabbitMQ entegrasyonu yapılacak.
     */
    @Transactional
    @Scheduled(fixedDelay = 5000)
    public void publish() {
        var batch = outboxRepo.findTop50ByStatusOrderByCreatedAtAsc(OutboxStatus.NEW);
        for (OutboxEvent ev : batch) {
            try {
                // TODO broker publish
                log.info("[OUTBOX] Publishing {} type={} aggId={}", ev.getId(), ev.getEventType(), ev.getAggregateId());
                ev.setStatus(OutboxStatus.SENT);
                ev.setAttemptCount(ev.getAttemptCount() + 1);
                ev.setLastAttemptAt(LocalDateTime.now());
                outboxRepo.save(ev);
            } catch (Exception e) {
                log.error("[OUTBOX] Publish failed {} -> {}", ev.getId(), e.getMessage());
                ev.setStatus(OutboxStatus.FAILED);
                ev.setAttemptCount(ev.getAttemptCount() + 1);
                ev.setLastAttemptAt(LocalDateTime.now());
                outboxRepo.save(ev);
            }
        }
    }
}