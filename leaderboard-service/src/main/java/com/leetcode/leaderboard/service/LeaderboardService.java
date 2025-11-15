package com.leetcode.leaderboard.service;

import com.leetcode.common.dto.LeaderboardEntry;
import com.leetcode.common.model.Submission;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * LeaderboardService manages competition rankings using Redis Sorted Sets.
 * Optimized for high-throughput updates and queries with O(log N) complexity.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class LeaderboardService {

    private final RedisTemplate<String, Object> redisTemplate;
    private final SimpMessagingTemplate messagingTemplate;

    private static final String LEADERBOARD_KEY_PREFIX = "leaderboard:competition:";
    private static final String USER_SCORE_KEY_PREFIX = "user:score:";

    /**
     * Update leaderboard when a user solves a problem
     */
    public void updateLeaderboard(Long competitionId, Submission submission) {
        log.info("Updating leaderboard for competition: {}, user: {}", competitionId, submission.getUserId());

        String leaderboardKey = LEADERBOARD_KEY_PREFIX + competitionId;
        String userScoreKey = USER_SCORE_KEY_PREFIX + competitionId + ":" + submission.getUserId();

        // Get or initialize user stats
        LeaderboardEntry entry = getUserStats(competitionId, submission.getUserId());
        if (entry == null) {
            entry = LeaderboardEntry.builder()
                    .userId(submission.getUserId())
                    .username("User " + submission.getUserId()) // In real app, fetch from user service
                    .totalScore(0)
                    .problemsSolved(0)
                    .lastSubmissionTime(0L)
                    .build();
        }

        // Update stats
        entry.setTotalScore(entry.getTotalScore() + submission.getScore());
        entry.setProblemsSolved(entry.getProblemsSolved() + 1);
        entry.setLastSubmissionTime(submission.getCompletedAt().toInstant(ZoneOffset.UTC).toEpochMilli());

        // Store updated entry
        redisTemplate.opsForHash().put(userScoreKey, "totalScore", entry.getTotalScore());
        redisTemplate.opsForHash().put(userScoreKey, "problemsSolved", entry.getProblemsSolved());
        redisTemplate.opsForHash().put(userScoreKey, "lastSubmissionTime", entry.getLastSubmissionTime());

        // Update sorted set (score = totalScore * 1000000 - submissionTime for proper ordering)
        double score = entry.getScore();
        redisTemplate.opsForZSet().add(leaderboardKey, entry.getUserId(), score);

        log.info("Leaderboard updated for user: {}, new score: {}", submission.getUserId(), entry.getTotalScore());

        // Broadcast leaderboard update via WebSocket
        List<LeaderboardEntry> topEntries = getTopN(competitionId, 100);
        messagingTemplate.convertAndSend("/topic/leaderboard/" + competitionId, topEntries);
    }

    /**
     * Get top N entries from leaderboard
     * Uses Redis ZREVRANGE for O(log N + M) complexity where M is the number of entries returned
     */
    public List<LeaderboardEntry> getTopN(Long competitionId, int n) {
        log.info("Fetching top {} entries for competition: {}", n, competitionId);

        String leaderboardKey = LEADERBOARD_KEY_PREFIX + competitionId;

        // Get top N user IDs (sorted by score descending)
        Set<ZSetOperations.TypedTuple<Object>> topUsers = redisTemplate.opsForZSet()
                .reverseRangeWithScores(leaderboardKey, 0, n - 1);

        if (topUsers == null || topUsers.isEmpty()) {
            return new ArrayList<>();
        }

        List<LeaderboardEntry> entries = new ArrayList<>();
        int rank = 1;

        for (ZSetOperations.TypedTuple<Object> tuple : topUsers) {
            Long userId = (Long) tuple.getValue();
            LeaderboardEntry entry = getUserStats(competitionId, userId);

            if (entry != null) {
                entry.setRank(rank++);
                entries.add(entry);
            }
        }

        return entries;
    }

    /**
     * Get user's rank in competition
     */
    public Integer getUserRank(Long competitionId, Long userId) {
        String leaderboardKey = LEADERBOARD_KEY_PREFIX + competitionId;
        Long rank = redisTemplate.opsForZSet().reverseRank(leaderboardKey, userId);
        return rank != null ? rank.intValue() + 1 : null;
    }

    /**
     * Get user's stats from competition
     */
    public LeaderboardEntry getUserStats(Long competitionId, Long userId) {
        String userScoreKey = USER_SCORE_KEY_PREFIX + competitionId + ":" + userId;

        Integer totalScore = (Integer) redisTemplate.opsForHash().get(userScoreKey, "totalScore");
        if (totalScore == null) {
            return null;
        }

        Integer problemsSolved = (Integer) redisTemplate.opsForHash().get(userScoreKey, "problemsSolved");
        Long lastSubmissionTime = (Long) redisTemplate.opsForHash().get(userScoreKey, "lastSubmissionTime");

        return LeaderboardEntry.builder()
                .userId(userId)
                .username("User " + userId)
                .totalScore(totalScore)
                .problemsSolved(problemsSolved)
                .lastSubmissionTime(lastSubmissionTime)
                .rank(getUserRank(competitionId, userId))
                .build();
    }

    /**
     * Get leaderboard page (for pagination)
     */
    public List<LeaderboardEntry> getPage(Long competitionId, int page, int size) {
        log.info("Fetching leaderboard page {} (size: {}) for competition: {}", page, size, competitionId);

        String leaderboardKey = LEADERBOARD_KEY_PREFIX + competitionId;

        long start = (long) page * size;
        long end = start + size - 1;

        Set<ZSetOperations.TypedTuple<Object>> pageUsers = redisTemplate.opsForZSet()
                .reverseRangeWithScores(leaderboardKey, start, end);

        if (pageUsers == null || pageUsers.isEmpty()) {
            return new ArrayList<>();
        }

        List<LeaderboardEntry> entries = new ArrayList<>();
        int rank = (int) start + 1;

        for (ZSetOperations.TypedTuple<Object> tuple : pageUsers) {
            Long userId = (Long) tuple.getValue();
            LeaderboardEntry entry = getUserStats(competitionId, userId);

            if (entry != null) {
                entry.setRank(rank++);
                entries.add(entry);
            }
        }

        return entries;
    }

    /**
     * Clear leaderboard for a competition
     */
    public void clearLeaderboard(Long competitionId) {
        log.info("Clearing leaderboard for competition: {}", competitionId);

        String leaderboardKey = LEADERBOARD_KEY_PREFIX + competitionId;
        redisTemplate.delete(leaderboardKey);

        // Also clear user score keys - in production, use Redis SCAN for this
        String pattern = USER_SCORE_KEY_PREFIX + competitionId + ":*";
        Set<String> keys = redisTemplate.keys(pattern);
        if (keys != null && !keys.isEmpty()) {
            redisTemplate.delete(keys);
        }
    }
}
