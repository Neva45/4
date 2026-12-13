package edu.platform.test_access.listener;

import edu.platform.test_access.dto.EnrollmentCreatedEvent;
import edu.platform.test_access.entity.InboxEvent;
import edu.platform.test_access.entity.TestAccess;
import edu.platform.test_access.repository.InboxEventRepository;
import edu.platform.test_access.repository.TestAccessRepository;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class EnrollmentListener {

    private static final String HANDLER_ID = "test-access-handler-v1"; // Уникальный ID обработчика

    private final TestAccessRepository repository;
    private final InboxEventRepository inboxRepository;

    public EnrollmentListener(TestAccessRepository repository, InboxEventRepository inboxRepository) {
        this.repository = repository;
        this.inboxRepository = inboxRepository;
    }

    @RabbitListener(queues = "enrollment.queue")
    @Transactional // Вся логика ниже выполняется в одной транзакции
    public void handleEnrollmentCreated(EnrollmentCreatedEvent event) {
        System.out.println("📥 [CONSUMER] Получено событие: " + event.getEventId());

        // 1. ПРОВЕРКА INBOX: было ли уже обработано это событие?
        if (inboxRepository.existsByEventIdAndHandlerId(event.getEventId(), HANDLER_ID)) {
            System.out.println("⚠️ [INBOX] Дубликат! Событие " + event.getEventId() + " уже обработано. Пропускаем.");
            return; // Выходим, ack отправится автоматически
        }

        // 2. Если ошибка (для проверки DLQ из пункта 10, можно закомментировать)
        if (event.getUserId() == 44L) {
            System.out.println("💥 [ERROR] Временная ошибка БД!");
            throw new RuntimeException("Database connection timeout");
        }

        // 3. Сохраняем результат варианта (доступ к тесту)
        TestAccess access = new TestAccess(event.getUserId(), event.getCourseId(), event.getEnrollmentId());
        repository.save(access);
        System.out.println("💾 [CONSUMER] Доступ к тесту сохранен для " + event.getUserId());

        // 4. Сохраняем запись в INBOX
        inboxRepository.save(new InboxEvent(event.getEventId(), HANDLER_ID));
        System.out.println("🛡️ [INBOX] Событие " + event.getEventId() + " зафиксировано в Inbox.");

                // ==========================================
        // ПАУЗА ДЛЯ ПРОВЕРКИ (ПУНКТ 15)
        // ==========================================
        try {
            System.out.println("⏳ [CONSUMER] Задержка перед ACK... Выключите контейнер сейчас!");
            Thread.sleep(15000); 
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        System.out.println("✅ [CONSUMER] ACK отправлен.");
    }
}