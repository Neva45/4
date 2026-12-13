package edu.platform.test_access.dto;

import java.io.Serializable;

public class EnrollmentCreatedEvent implements Serializable {
    private String eventId;
    private Long enrollmentId;
    private Long courseId;
    private Long userId;

    // Пустой конструктор нужен для Jackson
    public EnrollmentCreatedEvent() {}

    public EnrollmentCreatedEvent(String eventId, Long enrollmentId, Long courseId, Long userId) {
        this.eventId = eventId;
        this.enrollmentId = enrollmentId;
        this.courseId = courseId;
        this.userId = userId;
    }

    // --- ГЕТТЕРЫ И СЕТТЕРЫ ---
    public String getEventId() { return eventId; }
    public void setEventId(String eventId) { this.eventId = eventId; }

    public Long getEnrollmentId() { return enrollmentId; }
    public void setEnrollmentId(Long enrollmentId) { this.enrollmentId = enrollmentId; }

    public Long getCourseId() { return courseId; }
    public void setCourseId(Long courseId) { this.courseId = courseId; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
}