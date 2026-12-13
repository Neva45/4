package edu.platform.test_access.listener;

import edu.platform.test_access.dto.EnrollmentCreatedEvent;
import edu.platform.test_access.entity.BonusLog;
import edu.platform.test_access.entity.InboxEvent;
import edu.platform.test_access.repository.BonusLogRepository;
import edu.platform.test_access.repository.InboxEventRepository;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class BonusListener {

    // ДРУГОЙ handlerId!
    private static final String HANDLER_ID = "bonus-handler-v1"; 

    private final BonusLogRepository bonusRepository;
    private final InboxEventRepository inboxRepository;

    public BonusListener(BonusLogRepository bonusRepository, InboxEventRepository inboxRepository) {
        this.bonusRepository = bonusRepository;
        this.inboxRepository = inboxRepository;
    }

    @RabbitListener(queues = "enrollment.queue")
    @Transactional
    public void handleEnrollmentCreated(EnrollmentCreatedEvent event) {
        System.out.println("🎁 [BONUS LISTENER] Получено событие: " + event.getEventId());

        if (inboxRepository.existsByEventIdAndHandlerId(event.getEventId(), HANDLER_ID)) {
            System.out.println("⚠️ [BONUS INBOX] Дубликат! Пропускаем.");
            return;
        }

        bonusRepository.save(new BonusLog(event.getUserId(), event.getCourseId()));
        System.out.println("💰 [BONUS LISTENER] Бонусы начислены пользователю " + event.getUserId());

        inboxRepository.save(new InboxEvent(event.getEventId(), HANDLER_ID));
        System.out.println("🛡️ [BONUS INBOX] Событие зафиксировано.");
    }
}