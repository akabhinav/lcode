package com.leetcode.submission.repository;

import com.leetcode.common.model.Submission;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SubmissionRepository extends JpaRepository<Submission, Long> {

    Page<Submission> findByUserId(Long userId, Pageable pageable);

    Page<Submission> findByProblemId(Long problemId, Pageable pageable);

    Page<Submission> findByCompetitionId(Long competitionId, Pageable pageable);

    List<Submission> findByCompetitionIdAndStatus(Long competitionId, Submission.Status status);

    @Query("SELECT s FROM Submission s WHERE s.competitionId = :competitionId AND s.userId = :userId ORDER BY s.submittedAt DESC")
    List<Submission> findByCompetitionIdAndUserId(Long competitionId, Long userId);

    @Query("SELECT s FROM Submission s WHERE s.userId = :userId AND s.problemId = :problemId AND s.status = 'ACCEPTED' ORDER BY s.submittedAt ASC")
    List<Submission> findAcceptedSubmissions(Long userId, Long problemId);
}
