package com.leetcode.problem.service;

import com.leetcode.common.model.Problem;
import com.leetcode.problem.repository.ProblemRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class ProblemService {

    private final ProblemRepository problemRepository;

    @Cacheable(value = "problems", key = "#id")
    public Problem getProblemById(Long id) {
        log.info("Fetching problem with id: {}", id);
        return problemRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Problem not found with id: " + id));
    }

    @Cacheable(value = "problemsList", key = "#pageable.pageNumber + '-' + #pageable.pageSize")
    public Page<Problem> getAllProblems(Pageable pageable) {
        log.info("Fetching all problems, page: {}", pageable.getPageNumber());
        return problemRepository.findAll(pageable);
    }

    @Cacheable(value = "problemsByDifficulty", key = "#difficulty + '-' + #pageable.pageNumber")
    public Page<Problem> getProblemsByDifficulty(Problem.Difficulty difficulty, Pageable pageable) {
        log.info("Fetching problems by difficulty: {}", difficulty);
        return problemRepository.findByDifficulty(difficulty, pageable);
    }

    @Cacheable(value = "problemsByTag", key = "#tag + '-' + #pageable.pageNumber")
    public Page<Problem> getProblemsByTag(String tag, Pageable pageable) {
        log.info("Fetching problems by tag: {}", tag);
        return problemRepository.findByTag(tag, pageable);
    }

    public List<Problem> getProblemsByIds(List<Long> ids) {
        log.info("Fetching problems by ids: {}", ids);
        return problemRepository.findByIdIn(ids);
    }

    @Transactional
    @CacheEvict(value = {"problems", "problemsList", "problemsByDifficulty", "problemsByTag"}, allEntries = true)
    public Problem createProblem(Problem problem) {
        log.info("Creating new problem: {}", problem.getTitle());
        return problemRepository.save(problem);
    }

    @Transactional
    @CacheEvict(value = {"problems", "problemsList", "problemsByDifficulty", "problemsByTag"}, allEntries = true)
    public Problem updateProblem(Long id, Problem problem) {
        log.info("Updating problem with id: {}", id);
        Problem existingProblem = getProblemById(id);

        existingProblem.setTitle(problem.getTitle());
        existingProblem.setDescription(problem.getDescription());
        existingProblem.setDifficulty(problem.getDifficulty());
        existingProblem.setTags(problem.getTags());
        existingProblem.setTestCases(problem.getTestCases());
        existingProblem.setStarterCode(problem.getStarterCode());
        existingProblem.setTimeLimit(problem.getTimeLimit());
        existingProblem.setMemoryLimit(problem.getMemoryLimit());

        return problemRepository.save(existingProblem);
    }

    @Transactional
    @CacheEvict(value = {"problems", "problemsList", "problemsByDifficulty", "problemsByTag"}, allEntries = true)
    public void deleteProblem(Long id) {
        log.info("Deleting problem with id: {}", id);
        problemRepository.deleteById(id);
    }
}
