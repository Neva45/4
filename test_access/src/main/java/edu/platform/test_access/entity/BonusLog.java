package edu.platform.test_access.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "bonus_logs")
public class BonusLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long userId;
    private Long courseId;

    public BonusLog() {}
    public BonusLog(Long userId, Long courseId) {
        this.userId = userId;
        this.courseId = courseId;
    }
    // Геттеры и сеттеры...
    public Long getId() { return id; }
}