package edu.platform.enrollment;

import edu.platform.enrollment.service.EnrollmentService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.util.Map;

@RestController
@RequestMapping("/api/enrollments")
public class EnrollmentController {

    private final EnrollmentService enrollmentService;

    public EnrollmentController(EnrollmentService enrollmentService) {
        this.enrollmentService = enrollmentService;
    }

    @PostMapping
    public Mono<ResponseEntity<String>> createEnrollment(
            @RequestHeader(value = "Idempotency-Key", required = true) String idempotencyKey,
            @RequestBody Map<String, Long> body) {
        
        Long courseId = body.get("courseId");
        Long userId = body.get("userId");

        return enrollmentService.createEnrollment(idempotencyKey, courseId, userId)
                .map(responseBody -> ResponseEntity.status(HttpStatus.CREATED).body(responseBody));
    }
}