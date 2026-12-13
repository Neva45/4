package edu.platform.test_access.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "idempotency_records")
public class IdempotencyRecord {
    @Id
    @Column(name = "idempotency_key", nullable = false, unique = true)
    private String key;

    @Column(name = "request_hash", nullable = false)
    private String requestHash;

    // Обратите внимание: это Integer (число)
    @Column(name = "response_status")
    private Integer responseStatus;

    // А это String (текст)
    @Column(name = "response_body", columnDefinition = "TEXT")
    private String responseBody;

    private LocalDateTime createdAt = LocalDateTime.now();

    // Пустой конструктор
    public IdempotencyRecord() {}

    // Конструктор со всеми полями
    public IdempotencyRecord(String key, String requestHash, Integer responseStatus, String responseBody) {
        this.key = key;
        this.requestHash = requestHash;
        this.responseStatus = responseStatus;
        this.responseBody = responseBody;
    }

    // --- ГЕТТЕРЫ И СЕТТЕРЫ ---
    public String getKey() { return key; }
    public void setKey(String key) { this.key = key; }

    public String getRequestHash() { return requestHash; }
    public void setRequestHash(String requestHash) { this.requestHash = requestHash; }

    public Integer getResponseStatus() { return responseStatus; }
    public void setResponseStatus(Integer responseStatus) { this.responseStatus = responseStatus; }

    public String getResponseBody() { return responseBody; }
    public void setResponseBody(String responseBody) { this.responseBody = responseBody; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}