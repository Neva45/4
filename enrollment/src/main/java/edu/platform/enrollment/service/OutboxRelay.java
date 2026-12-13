package edu.platform.enrollment.service;

import edu.platform.enrollment.config.RabbitMQConfig;
import edu.platform.enrollment.entity.OutboxEvent;
import edu.platform.enrollment.repository.OutboxRepository;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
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
                // --- ИСПРАВЛЕННАЯ ОТПРАВКА ---
                // Берем наш JSON и превращаем его в байты, указывая, что это JSON
                Message message = MessageBuilder
                        .withBody(event.getPayload().getBytes(StandardCharsets.UTF_8))
                        .setContentType(MessageProperties.CONTENT_TYPE_JSON)
                        .setContentEncoding("UTF-8")
                        .build();

                // Отправляем как сырое сообщение, без конвертеров
                rabbitTemplate.send(RabbitMQConfig.EXCHANGE_NAME, RabbitMQConfig.ROUTING_KEY, message);
                
                System.out.println("📤 [RELAY] Сообщение отправлено в RabbitMQ! Ждем...");

                // ПАУЗА ДЛЯ ТЕСТА (ПУНКТ 13) - если вы уже прошли 13, можете удалить Thread.sleep
                try {
                    Thread.sleep(10000); // Уменьшил до 10 сек, чтобы не ждать долго
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }

                // Отмечаем как обработанное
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