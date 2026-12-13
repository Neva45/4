package edu.platform.test_access.listener;

import edu.platform.test_access.dto.EnrollmentCreatedEvent;
import edu.platform.test_access.entity.TestAccess;
import edu.platform.test_access.repository.TestAccessRepository;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class EnrollmentListener {

    private final TestAccessRepository repository;

    public EnrollmentListener(TestAccessRepository repository) {
        this.repository = repository;
    }

    @RabbitListener(queues = "enrollment.queue")
    public void handleEnrollmentCreated(EnrollmentCreatedEvent event) {
        System.out.println("📥 [CONSUMER] Получено событие: " + event.getEventId());

        // СИМУЛЯЦИЯ ВРЕМЕННОЙ ОШИБКИ
        if (event.getUserId() == 44L) {
            System.out.println("💥 [ERROR] Временная ошибка БД! Выбрасываем исключение...");
            throw new AmqpRejectAndDontRequeueException("Database connection timeout");
        }

        TestAccess access = new TestAccess(event.getUserId(), event.getCourseId(), event.getEnrollmentId());
        repository.save(access);
        System.out.println("💾 [CONSUMER] Доступ сохранен для " + event.getUserId());
    }
}