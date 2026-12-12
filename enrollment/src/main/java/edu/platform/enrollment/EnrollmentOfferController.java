package edu.platform.enrollment;

import edu.platform.enrollment.dto.CourseOffer;
import edu.platform.enrollment.dto.EnrollmentOffer;
import edu.platform.enrollment.exception.CatalogUnavailableException;
import edu.platform.enrollment.exception.CourseNotFoundException;
import edu.platform.enrollment.dto.QuizInfo;
import io.github.resilience4j.bulkhead.Bulkhead;
import io.github.resilience4j.bulkhead.BulkheadRegistry;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.reactor.bulkhead.operator.BulkheadOperator;
import io.github.resilience4j.reactor.circuitbreaker.operator.CircuitBreakerOperator;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

import java.time.Duration;

@RestController
@RequestMapping("/api/enrollment-offers")
public class EnrollmentOfferController {

    private final WebClient catalogWebClient;
    private final MeterRegistry meterRegistry;
    private final CircuitBreaker circuitBreaker;
    private final Bulkhead bulkhead;

    public EnrollmentOfferController(WebClient catalogWebClient, 
                                     MeterRegistry meterRegistry,
                                     CircuitBreakerRegistry circuitBreakerRegistry,
                                     BulkheadRegistry bulkheadRegistry) {
        this.catalogWebClient = catalogWebClient;
        this.meterRegistry = meterRegistry;
        // Получаем настроенные экземпляры из application.yml
        this.circuitBreaker = circuitBreakerRegistry.circuitBreaker("catalogCircuitBreaker");
        this.bulkhead = bulkheadRegistry.bulkhead("catalogBulkhead");
    }

    @GetMapping
    public Mono<EnrollmentOffer> getEnrollmentOffer(
            @RequestParam Long courseId,
            @RequestParam(required = false) Long delay) {

        return catalogWebClient.get()
                .uri(uriBuilder -> {
                    var builder = uriBuilder.path("/api/courses/{id}/offer");
                    if (delay != null) builder.queryParam("delay", delay);
                    return builder.build(courseId);
                })
                .retrieve()
                .bodyToMono(CourseOffer.class)
                // 1. Лимит одновременных запросов (Bulkhead)
                .transformDeferred(BulkheadOperator.of(bulkhead))
                // 2. Повторы (Retry) для 503 и сетевых ошибок
                .retryWhen(Retry.backoff(2, Duration.ofMillis(100))
                        .maxBackoff(Duration.ofMillis(300))
                        .filter(this::isRetryable)
                        .onRetryExhaustedThrow((spec, signal) -> signal.failure()))
                .timeout(Duration.ofSeconds(1))
                // 3. Circuit Breaker (срабатывает, если Retry не помог)
                .transformDeferred(CircuitBreakerOperator.of(circuitBreaker))
                .onErrorMap(WebClientResponseException.class, ex -> {
                    if (ex.getStatusCode().value() == 404) {
                        return new CourseNotFoundException(courseId);
                    }
                    return ex;
                })
                .onErrorMap(WebClientRequestException.class,
                        ex -> new CatalogUnavailableException("Catalog service is currently unavailable"))
                .map(offer -> new EnrollmentOffer(
                        offer.courseId(),
                        offer.title(),
                        offer.price()
                ))
                .doOnSuccess(offer -> meterRegistry.counter("enrollment_requests_total",
                        "operation", "get_enrollment_offer",
                        "result", "success").increment())
                .doOnError(error -> meterRegistry.counter("enrollment_requests_total",
                        "operation", "get_enrollment_offer",
                        "result", "error").increment());
    }

    @GetMapping("/quiz")
    public Mono<QuizInfo> getQuizInfo(@RequestParam Long courseId) {
        return catalogWebClient.get()
                .uri("/api/courses/{id}/quiz", courseId)
                .retrieve()
                .bodyToMono(QuizInfo.class)
                .transformDeferred(BulkheadOperator.of(bulkhead))
                .retryWhen(Retry.backoff(2, Duration.ofMillis(100))
                        .maxBackoff(Duration.ofMillis(300))
                        .filter(this::isRetryable)
                        .onRetryExhaustedThrow((spec, signal) -> signal.failure()))
                .timeout(Duration.ofSeconds(1))
                .transformDeferred(CircuitBreakerOperator.of(circuitBreaker))
                .onErrorMap(WebClientResponseException.NotFound.class,
                        ex -> new CourseNotFoundException(courseId))
                .onErrorMap(WebClientRequestException.class,
                        ex -> new CatalogUnavailableException("Catalog service is unavailable"));
    }

    private boolean isRetryable(Throwable throwable) {
        if (throwable instanceof WebClientRequestException) {
            return true;
        }
        if (throwable instanceof WebClientResponseException ex) {
            return ex.getStatusCode().value() == 503;
        }
        return false;
    }
}