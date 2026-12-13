package edu.platform.test_access.controller;

import edu.platform.test_access.service.TestResultService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/tests")
public class TestResultController {

    private final TestResultService testResultService;

    public TestResultController(TestResultService testResultService) {
        this.testResultService = testResultService;
    }

    @PostMapping("/results")
    public ResponseEntity<String> saveResult(
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @RequestBody Map<String, Object> body) {
        
        Long userId = Long.valueOf(body.get("userId").toString());
        Long courseId = Long.valueOf(body.get("courseId").toString());
        Integer score = (Integer) body.get("score");

        String response = testResultService.saveResult(idempotencyKey, userId, courseId, score);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}