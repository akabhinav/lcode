package com.leetcode.common.dto;

import com.leetcode.common.model.Submission;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubmissionResponse {
    private Long id;
    private Long userId;
    private Long problemId;
    private Long competitionId;
    private Submission.Language language;
    private Submission.Status status;
    private String output;
    private String error;
    private Integer executionTime;
    private Integer memoryUsed;
    private Integer score;
    private Integer passedTests;
    private Integer totalTests;
    private LocalDateTime submittedAt;
    private LocalDateTime completedAt;

    public static SubmissionResponse from(Submission submission) {
        return SubmissionResponse.builder()
                .id(submission.getId())
                .userId(submission.getUserId())
                .problemId(submission.getProblemId())
                .competitionId(submission.getCompetitionId())
                .language(submission.getLanguage())
                .status(submission.getStatus())
                .output(submission.getOutput())
                .error(submission.getError())
                .executionTime(submission.getExecutionTime())
                .memoryUsed(submission.getMemoryUsed())
                .score(submission.getScore())
                .passedTests(submission.getPassedTests())
                .totalTests(submission.getTotalTests())
                .submittedAt(submission.getSubmittedAt())
                .completedAt(submission.getCompletedAt())
                .build();
    }
}
