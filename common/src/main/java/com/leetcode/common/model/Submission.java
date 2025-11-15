package com.leetcode.common.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "submissions", indexes = {
    @Index(name = "idx_user_id", columnList = "userId"),
    @Index(name = "idx_problem_id", columnList = "problemId"),
    @Index(name = "idx_competition_id", columnList = "competitionId"),
    @Index(name = "idx_status", columnList = "status"),
    @Index(name = "idx_submitted_at", columnList = "submittedAt")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Submission {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long userId;

    @Column(nullable = false)
    private Long problemId;

    private Long competitionId;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String code;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Language language;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private Status status = Status.PENDING;

    @Column(columnDefinition = "TEXT")
    private String output;

    @Column(columnDefinition = "TEXT")
    private String error;

    private Integer executionTime; // milliseconds
    private Integer memoryUsed; // KB

    private Integer score; // Total points earned
    private Integer passedTests;
    private Integer totalTests;

    @Column(nullable = false)
    private LocalDateTime submittedAt;

    private LocalDateTime completedAt;

    @PrePersist
    protected void onCreate() {
        if (submittedAt == null) {
            submittedAt = LocalDateTime.now();
        }
    }

    public enum Status {
        PENDING,
        RUNNING,
        ACCEPTED,
        WRONG_ANSWER,
        TIME_LIMIT_EXCEEDED,
        MEMORY_LIMIT_EXCEEDED,
        RUNTIME_ERROR,
        COMPILATION_ERROR,
        INTERNAL_ERROR
    }

    public enum Language {
        JAVA("java", "21"),
        PYTHON("python", "3.11"),
        JAVASCRIPT("javascript", "node:20"),
        CPP("cpp", "g++:11"),
        GO("go", "1.21");

        private final String name;
        private final String version;

        Language(String name, String version) {
            this.name = name;
            this.version = version;
        }

        public String getName() {
            return name;
        }

        public String getVersion() {
            return version;
        }
    }
}
