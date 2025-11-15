package com.leetcode.gateway.listener;

import com.leetcode.common.dto.ExecutionResult;
import com.leetcode.common.model.Problem;
import com.leetcode.common.model.Submission;
import com.leetcode.executor.service.CodeExecutor;
import com.leetcode.gateway.config.RabbitMQConfig;
import com.leetcode.problem.service.ProblemService;
import com.leetcode.submission.repository.SubmissionRepository;
import com.leetcode.submission.service.SubmissionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * Listener for processing code submissions asynchronously.
 * Multiple instances can run for horizontal scaling.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class SubmissionListener {

    private final SubmissionRepository submissionRepository;
    private final SubmissionService submissionService;
    private final ProblemService problemService;
    private final CodeExecutor codeExecutor;

    @RabbitListener(queues = RabbitMQConfig.SUBMISSION_QUEUE, concurrency = "10-50")
    public void processSubmission(Long submissionId) {
        log.info("Processing submission: {}", submissionId);

        try {
            // Fetch submission
            Submission submission = submissionRepository.findById(submissionId)
                    .orElseThrow(() -> new RuntimeException("Submission not found: " + submissionId));

            // Update status to RUNNING
            submission.setStatus(Submission.Status.RUNNING);
            submissionRepository.save(submission);

            // Fetch problem and test cases
            Problem problem = problemService.getProblemById(submission.getProblemId());

            // Execute code
            ExecutionResult result = codeExecutor.execute(
                    submission.getCode(),
                    submission.getLanguage(),
                    problem.getTestCases(),
                    problem.getTimeLimit(),
                    problem.getMemoryLimit()
            );

            result.setSubmissionId(submissionId);

            // Update submission with result
            submissionService.updateSubmissionResult(submissionId, result);

            log.info("Submission {} processed successfully. Status: {}", submissionId, result.getStatus());

        } catch (Exception e) {
            log.error("Error processing submission: {}", submissionId, e);

            // Update submission with error
            ExecutionResult errorResult = ExecutionResult.builder()
                    .submissionId(submissionId)
                    .status(Submission.Status.INTERNAL_ERROR)
                    .error("Internal error: " + e.getMessage())
                    .build();

            submissionService.updateSubmissionResult(submissionId, errorResult);
        }
    }
}
