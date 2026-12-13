package edu.platform.test_access.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "test_accesses")
public class TestAccess {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long userId;
    private Long courseId;
    private Long enrollmentId;

    // Пустой конструктор обязателен для JPA
    public TestAccess() {}

    public TestAccess(Long userId, Long courseId, Long enrollmentId) {
        this.userId = userId;
        this.courseId = courseId;
        this.enrollmentId = enrollmentId;
    }

    // --- ГЕТТЕРЫ И СЕТТЕРЫ ---
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public Long getCourseId() { return courseId; }
    public void setCourseId(Long courseId) { this.courseId = courseId; }

    public Long getEnrollmentId() { return enrollmentId; }
    public void setEnrollmentId(Long enrollmentId) { this.enrollmentId = enrollmentId; }
}