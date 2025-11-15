package com.leetcode.submission.service;

import com.leetcode.common.dto.ExecutionResult;
import com.leetcode.common.dto.SubmissionRequest;
import com.leetcode.common.dto.SubmissionResponse;
import com.leetcode.common.model.Submission;
import com.leetcode.submission.repository.SubmissionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * SubmissionService handles code submissions with async processing.
 * Uses RabbitMQ for distributing work across executor instances.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class SubmissionService {

    private final SubmissionRepository submissionRepository;
    private final RabbitTemplate rabbitTemplate;
    private final SimpMessagingTemplate messagingTemplate;

    private static final String SUBMISSION_QUEUE = "submission.queue";
    private static final String SUBMISSION_EXCHANGE = "submission.exchange";

    @Transactional
    public SubmissionResponse submitCode(SubmissionRequest request) {
        log.info("Creating submission for user: {}, problem: {}", request.getUserId(), request.getProblemId());

        // Create submission record
        Submission submission = Submission.builder()
                .userId(request.getUserId())
                .problemId(request.getProblemId())
                .competitionId(request.getCompetitionId())
                .code(request.getCode())
                .language(request.getLanguage())
                .status(Submission.Status.PENDING)
                .submittedAt(LocalDateTime.now())
                .build();

        submission = submissionRepository.save(submission);

        // Send to execution queue
        rabbitTemplate.convertAndSend(SUBMISSION_EXCHANGE, "submission.execute", submission.getId());

        log.info("Submission {} queued for execution", submission.getId());

        return SubmissionResponse.from(submission);
    }

    @Transactional
    public void updateSubmissionResult(Long submissionId, ExecutionResult result) {
        log.info("Updating submission {} with result", submissionId);

        Submission submission = submissionRepository.findById(submissionId)
                .orElseThrow(() -> new RuntimeException("Submission not found: " + submissionId));

        submission.setStatus(result.getStatus());
        submission.setExecutionTime(result.getExecutionTime());
        submission.setMemoryUsed(result.getMemoryUsed());
        submission.setScore(result.getScore());
        submission.setPassedTests(result.getPassedTests());
        submission.setTotalTests(result.getTotalTests());
        submission.setCompletedAt(LocalDateTime.now());

        if (result.getError() != null) {
            submission.setError(result.getError());
        }
        if (result.getOutput() != null) {
            submission.setOutput(result.getOutput());
        }

        submissionRepository.save(submission);

        // Send real-time update via WebSocket
        SubmissionResponse response = SubmissionResponse.from(submission);
        messagingTemplate.convertAndSend("/topic/submissions/" + submissionId, response);

        // Update leaderboard if part of competition
        if (submission.getCompetitionId() != null && result.getStatus() == Submission.Status.ACCEPTED) {
            rabbitTemplate.convertAndSend(SUBMISSION_EXCHANGE, "leaderboard.update", submission);
        }

        log.info("Submission {} updated successfully", submissionId);
    }

    public SubmissionResponse getSubmission(Long id) {
        Submission submission = submissionRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Submission not found: " + id));
        return SubmissionResponse.from(submission);
    }

    public Page<SubmissionResponse> getUserSubmissions(Long userId, Pageable pageable) {
        return submissionRepository.findByUserId(userId, pageable)
                .map(SubmissionResponse::from);
    }

    public Page<SubmissionResponse> getProblemSubmissions(Long problemId, Pageable pageable) {
        return submissionRepository.findByProblemId(problemId, pageable)
                .map(SubmissionResponse::from);
    }

    public Page<SubmissionResponse> getCompetitionSubmissions(Long competitionId, Pageable pageable) {
        return submissionRepository.findByCompetitionId(competitionId, pageable)
                .map(SubmissionResponse::from);
    }
}
