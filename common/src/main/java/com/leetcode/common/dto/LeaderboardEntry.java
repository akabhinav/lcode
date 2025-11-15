package com.leetcode.common.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LeaderboardEntry implements Serializable {
    private Long userId;
    private String username;
    private Integer totalScore;
    private Integer problemsSolved;
    private Long lastSubmissionTime; // Epoch milliseconds for tie-breaking
    private Integer rank;

    // For Redis sorted set scoring
    public double getScore() {
        // Higher total score is better
        // Earlier submission time is better for tie-breaking
        // Score = totalScore * 1000000 - lastSubmissionTime
        return totalScore * 1000000.0 - (lastSubmissionTime != null ? lastSubmissionTime : 0);
    }
}
