package edu.platform.enrollment.dto;

import java.io.Serializable;

public class EnrollmentCreatedEvent implements Serializable {
    private String eventId; // Уникальный ID события (UUID)
    private Long enrollmentId;
    private Long courseId;
    private Long userId;

    public EnrollmentCreatedEvent() {}

    public EnrollmentCreatedEvent(String eventId, Long enrollmentId, Long courseId, Long userId) {
        this.eventId = eventId;
        this.enrollmentId = enrollmentId;
        this.courseId = courseId;
        this.userId = userId;
    }

    // Геттеры и сеттеры (обязательны для сериализации)
    public String getEventId() { return eventId; }
    public void setEventId(String eventId) { this.eventId = eventId; }
    public Long getEnrollmentId() { return enrollmentId; }
    public void setEnrollmentId(Long enrollmentId) { this.enrollmentId = enrollmentId; }
    public Long getCourseId() { return courseId; }
    public void setCourseId(Long courseId) { this.courseId = courseId; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
}