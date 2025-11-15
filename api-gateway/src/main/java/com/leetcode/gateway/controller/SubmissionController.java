package com.leetcode.gateway.controller;

import com.leetcode.common.dto.SubmissionRequest;
import com.leetcode.common.dto.SubmissionResponse;
import com.leetcode.submission.service.SubmissionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/submissions")
@RequiredArgsConstructor
public class SubmissionController {

    private final SubmissionService submissionService;

    @PostMapping
    public ResponseEntity<SubmissionResponse> submitCode(@Valid @RequestBody SubmissionRequest request) {
        SubmissionResponse response = submissionService.submitCode(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<SubmissionResponse> getSubmission(@PathVariable Long id) {
        return ResponseEntity.ok(submissionService.getSubmission(id));
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<Page<SubmissionResponse>> getUserSubmissions(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(submissionService.getUserSubmissions(userId, PageRequest.of(page, size)));
    }

    @GetMapping("/problem/{problemId}")
    public ResponseEntity<Page<SubmissionResponse>> getProblemSubmissions(
            @PathVariable Long problemId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(submissionService.getProblemSubmissions(problemId, PageRequest.of(page, size)));
    }

    @GetMapping("/competition/{competitionId}")
    public ResponseEntity<Page<SubmissionResponse>> getCompetitionSubmissions(
            @PathVariable Long competitionId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(submissionService.getCompetitionSubmissions(competitionId, PageRequest.of(page, size)));
    }
}
