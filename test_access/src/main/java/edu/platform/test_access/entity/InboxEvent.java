package edu.platform.test_access.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "inbox_events", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"event_id", "handler_id"})
})
public class InboxEvent {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_id", nullable = false)
    private String eventId;

    @Column(name = "handler_id", nullable = false)
    private String handlerId;

    @Column(name = "processed_at")
    private LocalDateTime processedAt = LocalDateTime.now();

    public InboxEvent() {}

    public InboxEvent(String eventId, String handlerId) {
        this.eventId = eventId;
        this.handlerId = handlerId;
    }

    // Геттеры и сеттеры
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getEventId() { return eventId; }
    public void setEventId(String eventId) { this.eventId = eventId; }
    public String getHandlerId() { return handlerId; }
    public void setHandlerId(String handlerId) { this.handlerId = handlerId; }
    public LocalDateTime getProcessedAt() { return processedAt; }
    public void setProcessedAt(LocalDateTime processedAt) { this.processedAt = processedAt; }
}