package com.leetcode.problem.repository;

import com.leetcode.common.model.Problem;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProblemRepository extends JpaRepository<Problem, Long> {

    Page<Problem> findByDifficulty(Problem.Difficulty difficulty, Pageable pageable);

    @Query("SELECT p FROM Problem p WHERE :tag MEMBER OF p.tags")
    Page<Problem> findByTag(String tag, Pageable pageable);

    @Query("SELECT p FROM Problem p WHERE p.id IN :ids")
    List<Problem> findByIdIn(List<Long> ids);
}
