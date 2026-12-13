package edu.platform.test_access.repository;

import edu.platform.test_access.entity.InboxEvent;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InboxEventRepository extends JpaRepository<InboxEvent, Long> {
    // Проверяем, было ли уже обработано событие конкретным обработчиком
    boolean existsByEventIdAndHandlerId(String eventId, String handlerId);
}