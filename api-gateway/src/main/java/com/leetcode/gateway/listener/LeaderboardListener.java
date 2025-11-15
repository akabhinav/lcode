package com.leetcode.gateway.listener;

import com.leetcode.common.model.Submission;
import com.leetcode.gateway.config.RabbitMQConfig;
import com.leetcode.leaderboard.service.LeaderboardService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * Listener for updating leaderboard on successful submissions.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class LeaderboardListener {

    private final LeaderboardService leaderboardService;

    @RabbitListener(queues = RabbitMQConfig.LEADERBOARD_QUEUE, concurrency = "5-20")
    public void updateLeaderboard(Submission submission) {
        log.info("Updating leaderboard for submission: {}", submission.getId());

        try {
            if (submission.getCompetitionId() != null) {
                leaderboardService.updateLeaderboard(submission.getCompetitionId(), submission);
                log.info("Leaderboard updated successfully for competition: {}", submission.getCompetitionId());
            }
        } catch (Exception e) {
            log.error("Error updating leaderboard for submission: {}", submission.getId(), e);
        }
    }
}
