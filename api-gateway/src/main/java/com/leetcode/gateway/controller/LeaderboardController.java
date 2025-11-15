package com.leetcode.gateway.controller;

import com.leetcode.common.dto.LeaderboardEntry;
import com.leetcode.leaderboard.service.LeaderboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/leaderboard")
@RequiredArgsConstructor
public class LeaderboardController {

    private final LeaderboardService leaderboardService;

    @GetMapping("/competition/{competitionId}/top/{n}")
    public ResponseEntity<List<LeaderboardEntry>> getTopN(
            @PathVariable Long competitionId,
            @PathVariable int n) {
        return ResponseEntity.ok(leaderboardService.getTopN(competitionId, n));
    }

    @GetMapping("/competition/{competitionId}")
    public ResponseEntity<List<LeaderboardEntry>> getLeaderboardPage(
            @PathVariable Long competitionId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "100") int size) {
        return ResponseEntity.ok(leaderboardService.getPage(competitionId, page, size));
    }

    @GetMapping("/competition/{competitionId}/user/{userId}")
    public ResponseEntity<LeaderboardEntry> getUserStats(
            @PathVariable Long competitionId,
            @PathVariable Long userId) {
        LeaderboardEntry entry = leaderboardService.getUserStats(competitionId, userId);
        if (entry == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(entry);
    }

    @GetMapping("/competition/{competitionId}/user/{userId}/rank")
    public ResponseEntity<Integer> getUserRank(
            @PathVariable Long competitionId,
            @PathVariable Long userId) {
        Integer rank = leaderboardService.getUserRank(competitionId, userId);
        if (rank == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(rank);
    }

    @DeleteMapping("/competition/{competitionId}")
    public ResponseEntity<Void> clearLeaderboard(@PathVariable Long competitionId) {
        leaderboardService.clearLeaderboard(competitionId);
        return ResponseEntity.noContent().build();
    }
}
