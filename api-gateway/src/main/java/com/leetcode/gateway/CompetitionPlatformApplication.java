package com.leetcode.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication(scanBasePackages = "com.leetcode")
@EntityScan(basePackages = "com.leetcode.common.model")
@EnableJpaRepositories(basePackages = {
    "com.leetcode.problem.repository",
    "com.leetcode.submission.repository"
})
@EnableCaching
@EnableAsync
public class CompetitionPlatformApplication {

    public static void main(String[] args) {
        SpringApplication.run(CompetitionPlatformApplication.class, args);
    }
}
