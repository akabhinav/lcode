package com.leetcode.common.dto;

import com.leetcode.common.model.Submission;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubmissionRequest {

    @NotNull(message = "User ID is required")
    private Long userId;

    @NotNull(message = "Problem ID is required")
    private Long problemId;

    private Long competitionId;

    @NotBlank(message = "Code is required")
    private String code;

    @NotNull(message = "Language is required")
    private Submission.Language language;
}
