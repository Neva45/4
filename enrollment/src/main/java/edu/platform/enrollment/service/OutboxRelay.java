package edu.platform.enrollment.service;

import edu.platform.enrollment.config.RabbitMQConfig;
import edu.platform.enrollment.entity.OutboxEvent;
import edu.platform.enrollment.repository.OutboxRepository;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

@Component
public class OutboxRelay {

    private final OutboxRepository outboxRepository;
    private final RabbitTemplate rabbitTemplate;

    public OutboxRelay(OutboxRepository outboxRepository, RabbitTemplate rabbitTemplate) {
        this.outboxRepository = outboxRepository;
        this.rabbitTemplate = rabbitTemplate;
    }

    @Scheduled(fixedDelay = 2000)
    @Transactional
    public void processOutbox() {
        Optional<OutboxEvent> eventOpt = outboxRepository.findNextUnprocessedForUpdate();
        
        if (eventOpt.isPresent()) {
            OutboxEvent event = eventOpt.get();
            
            event.setLockedUntil(LocalDateTime.now().plusSeconds(30));
            outboxRepository.save(event);

            System.out.println("🔒 [RELAY] Захвачено событие: " + event.getEventId());

            try {
                // 1. Отправляем в RabbitMQ
                rabbitTemplate.convertAndSend(
                        RabbitMQConfig.EXCHANGE_NAME, 
                        RabbitMQConfig.ROUTING_KEY, 
                        event.getPayload()
                );
                System.out.println("📤 [RELAY] Сообщение отправлено в RabbitMQ! Ждем...");

                // ==========================================
                // ВРЕМЕННАЯ ПАУЗА ДЛЯ ТЕСТА (ПУНКТ 13)
                // ==========================================
                try {
                    System.out.println("⏳ [RELAY] ПАУЗА 20 СЕКУНД! Убейте контейнер СЕЙЧАС, чтобы транзакция не закоммитилась в БД!");
                    Thread.sleep(20000); 
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                // ==========================================

                // 2. Отмечаем как обработанное (Commit произойдет только в конце метода)
                event.setProcessed(true);
                outboxRepository.save(event);
                System.out.println("✅ [RELAY] Событие помечено как processed в БД.");
                
            } catch (Exception e) {
                System.out.println("❌ [RELAY] Ошибка отправки: " + e.getMessage());
                throw new RuntimeException("Failed to publish event", e);
            }
        }
    }
}