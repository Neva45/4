package edu.platform.enrollment.repository;

import edu.platform.enrollment.entity.OutboxEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface OutboxRepository extends JpaRepository<OutboxEvent, Long> {

    // Нативный SQL-запрос для захвата одного события (аренда)
    @Query(value = "SELECT * FROM outbox_events " +
            "WHERE processed = false AND (locked_until IS NULL OR locked_until < NOW()) " +
            "ORDER BY created_at ASC LIMIT 1 FOR UPDATE SKIP LOCKED", nativeQuery = true)
    Optional<OutboxEvent> findNextUnprocessedForUpdate();
}