package edu.platform.enrollment.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.platform.enrollment.dto.EnrollmentCreatedEvent;
import edu.platform.enrollment.entity.Enrollment;
import edu.platform.enrollment.entity.IdempotencyRecord;
import edu.platform.enrollment.entity.OutboxEvent;
import edu.platform.enrollment.exception.IdempotencyConflictException;
import edu.platform.enrollment.repository.EnrollmentRepository;
import edu.platform.enrollment.repository.IdempotencyRepository;
import edu.platform.enrollment.repository.OutboxRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.Optional;
import java.util.UUID;

@Service
public class EnrollmentService {

    private final EnrollmentRepository enrollmentRepository;
    private final IdempotencyRepository idempotencyRepository;
    private final OutboxRepository outboxRepository;
    private final ObjectMapper objectMapper;

    public EnrollmentService(EnrollmentRepository enrollmentRepository, 
                             IdempotencyRepository idempotencyRepository,
                             OutboxRepository outboxRepository,
                             ObjectMapper objectMapper) {
        this.enrollmentRepository = enrollmentRepository;
        this.idempotencyRepository = idempotencyRepository;
        this.outboxRepository = outboxRepository;
        this.objectMapper = objectMapper;
    }

    public Mono<String> createEnrollment(String idempotencyKey, Long courseId, Long userId) {
        return Mono.fromCallable(() -> processEnrollment(idempotencyKey, courseId, userId))
                .subscribeOn(Schedulers.boundedElastic());
    }

    @Transactional
    protected String processEnrollment(String idempotencyKey, Long courseId, Long userId) {
        String requestHash = courseId + "_" + userId;

        // 1. Проверка идемпотентности
        Optional<IdempotencyRecord> existingRecord = idempotencyRepository.findById(idempotencyKey);
        if (existingRecord.isPresent()) {
            IdempotencyRecord record = existingRecord.get();
            if (!record.getRequestHash().equals(requestHash)) {
                throw new IdempotencyConflictException("Idempotency-Key already used with different request body");
            }
            return record.getResponseBody();
        }

        // 2. Сохраняем запись на курс
        Enrollment enrollment = enrollmentRepository.save(new Enrollment(userId, courseId));
        String responseBody = "{\"enrollmentId\":" + enrollment.getId() + ",\"status\":\"CREATED\"}";

        // 3. Сохраняем ключ идемпотентности
        try {
            idempotencyRepository.save(new IdempotencyRecord(idempotencyKey, requestHash, 201, responseBody));
        } catch (Exception e) {
            throw new IdempotencyConflictException("Concurrent request with the same key");
        }

        // 4. СОХРАНЯЕМ В OUTBOX (вместо отправки в RabbitMQ)
        String eventId = UUID.randomUUID().toString();
        EnrollmentCreatedEvent event = new EnrollmentCreatedEvent(
                eventId, enrollment.getId(), courseId, userId
        );

        try {
            String payload = objectMapper.writeValueAsString(event);
            // Сохраняем событие в БД. Оно будет лежать там, пока Relay его не отправит.
            outboxRepository.save(new OutboxEvent(eventId, "EnrollmentCreated", payload));
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to serialize event payload", e);
        }

        return responseBody;
    }
}