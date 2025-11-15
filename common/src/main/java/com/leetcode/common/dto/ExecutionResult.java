package com.leetcode.common.dto;

import com.leetcode.common.model.Submission;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExecutionResult {
    private Long submissionId;
    private Submission.Status status;
    private String output;
    private String error;
    private Integer executionTime;
    private Integer memoryUsed;
    private Integer score;
    private Integer passedTests;
    private Integer totalTests;

    @Builder.Default
    private List<TestResult> testResults = new ArrayList<>();

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TestResult {
        private Integer testNumber;
        private Boolean passed;
        private String input;
        private String expectedOutput;
        private String actualOutput;
        private String error;
        private Integer executionTime;
    }
}
