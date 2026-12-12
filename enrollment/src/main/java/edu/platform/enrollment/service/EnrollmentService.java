package edu.platform.enrollment.service;

import edu.platform.enrollment.config.RabbitMQConfig;
import edu.platform.enrollment.dto.EnrollmentCreatedEvent;
import edu.platform.enrollment.entity.Enrollment;
import edu.platform.enrollment.entity.IdempotencyRecord;
import edu.platform.enrollment.exception.IdempotencyConflictException;
import edu.platform.enrollment.repository.EnrollmentRepository;
import edu.platform.enrollment.repository.IdempotencyRepository;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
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
    private final RabbitTemplate rabbitTemplate; // <-- Внедряем RabbitMQ

    public EnrollmentService(EnrollmentRepository enrollmentRepository, 
                             IdempotencyRepository idempotencyRepository,
                             RabbitTemplate rabbitTemplate) {
        this.enrollmentRepository = enrollmentRepository;
        this.idempotencyRepository = idempotencyRepository;
        this.rabbitTemplate = rabbitTemplate;
    }

    public Mono<String> createEnrollment(String idempotencyKey, Long courseId, Long userId) {
        return Mono.fromCallable(() -> processEnrollment(idempotencyKey, courseId, userId))
                .subscribeOn(Schedulers.boundedElastic());
    }

    @Transactional
    protected String processEnrollment(String idempotencyKey, Long courseId, Long userId) {
        String requestHash = courseId + "_" + userId;

        Optional<IdempotencyRecord> existingRecord = idempotencyRepository.findById(idempotencyKey);
        if (existingRecord.isPresent()) {
            IdempotencyRecord record = existingRecord.get();
            if (!record.getRequestHash().equals(requestHash)) {
                throw new IdempotencyConflictException("Idempotency-Key already used with different request body");
            }
            return record.getResponseBody(); // Возвращаем сохраненный ответ, НЕ отправляя новое событие
        }

        // 1. Сохраняем запись на курс
        Enrollment enrollment = enrollmentRepository.save(new Enrollment(userId, courseId));
        String responseBody = "{\"enrollmentId\":" + enrollment.getId() + ",\"status\":\"CREATED\"}";

        // 2. Сохраняем ключ идемпотентности
        try {
            idempotencyRepository.save(new IdempotencyRecord(idempotencyKey, requestHash, 201, responseBody));
        } catch (Exception e) {
            throw new IdempotencyConflictException("Concurrent request with the same key");
        }

        // 3. Публикуем событие в RabbitMQ
        // Генерируем уникальный eventId для этого события
        String eventId = UUID.randomUUID().toString();
        EnrollmentCreatedEvent event = new EnrollmentCreatedEvent(
                eventId, enrollment.getId(), courseId, userId
        );

        // Отправляем в обменник с ключом маршрутизации
        rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE_NAME, RabbitMQConfig.ROUTING_KEY, event);

        return responseBody;
    }
}