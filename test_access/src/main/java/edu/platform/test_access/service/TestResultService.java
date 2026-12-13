package edu.platform.test_access.service;

import edu.platform.test_access.entity.IdempotencyRecord;
import edu.platform.test_access.entity.TestResult;
import edu.platform.test_access.repository.IdempotencyRepository;
import edu.platform.test_access.repository.TestResultRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class TestResultService {

    private final TestResultRepository testResultRepository;
    private final IdempotencyRepository idempotencyRepository;

    public TestResultService(TestResultRepository testResultRepository, IdempotencyRepository idempotencyRepository) {
        this.testResultRepository = testResultRepository;
        this.idempotencyRepository = idempotencyRepository;
    }

    @Transactional
    public String saveResult(String idempotencyKey, Long userId, Long courseId, Integer score) {
        String requestHash = userId + "_" + courseId + "_" + score;

        // 1. Проверка ключа
        Optional<IdempotencyRecord> existingRecord = idempotencyRepository.findById(idempotencyKey);
        if (existingRecord.isPresent()) {
            IdempotencyRecord record = existingRecord.get();
            if (!record.getRequestHash().equals(requestHash)) {
                throw new RuntimeException("Idempotency-Key already used with different request body");
            }
            return record.getResponseBody(); // Возвращаем сохраненный ответ
        }

        // 2. Сохраняем результат
        TestResult result = testResultRepository.save(new TestResult(userId, courseId, score));
        String responseBody = "{\"resultId\":" + result.getId() + ",\"status\":\"SAVED\"}";

        // 3. Сохраняем ключ
        try {
            idempotencyRepository.save(new IdempotencyRecord(idempotencyKey, requestHash, 201, responseBody));
        } catch (Exception e) {
            throw new RuntimeException("Concurrent request with the same key");
        }

        return responseBody;
    }
}