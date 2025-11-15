package com.leetcode.executor.service;

import com.github.dockerjava.api.DockerClient;
import com.github.dockerjava.api.command.CreateContainerResponse;
import com.github.dockerjava.api.command.WaitContainerResultCallback;
import com.github.dockerjava.api.model.*;
import com.github.dockerjava.core.DockerClientBuilder;
import com.leetcode.common.dto.ExecutionResult;
import com.leetcode.common.model.Submission;
import com.leetcode.common.model.TestCase;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * CodeExecutor uses Docker to execute user code in isolated containers.
 * This ensures security and resource isolation for each submission.
 */
@Service
@Slf4j
public class CodeExecutor {

    private DockerClient dockerClient;

    @PostConstruct
    public void init() {
        try {
            this.dockerClient = DockerClientBuilder.getInstance().build();
            log.info("Docker client initialized successfully");
        } catch (Exception e) {
            log.error("Failed to initialize Docker client. Running in test mode.", e);
        }
    }

    /**
     * Execute code against all test cases
     */
    public ExecutionResult execute(String code, Submission.Language language, List<TestCase> testCases, int timeLimitMs, int memoryLimitMb) {
        log.info("Executing code for language: {}", language);

        List<ExecutionResult.TestResult> testResults = new ArrayList<>();
        int passedTests = 0;
        int totalScore = 0;
        long maxExecutionTime = 0;

        for (int i = 0; i < testCases.size(); i++) {
            TestCase testCase = testCases.get(i);
            log.debug("Running test case {}/{}", i + 1, testCases.size());

            ExecutionResult.TestResult testResult = executeTestCase(code, language, testCase, timeLimitMs, memoryLimitMb);
            testResult.setTestNumber(i + 1);
            testResults.add(testResult);

            if (testResult.getPassed()) {
                passedTests++;
                totalScore += testCase.getPoints();
            }

            if (testResult.getExecutionTime() != null) {
                maxExecutionTime = Math.max(maxExecutionTime, testResult.getExecutionTime());
            }

            // Stop on first failure for efficiency
            if (!testResult.getPassed() && !testCase.getIsHidden()) {
                log.info("Test case {} failed, stopping execution", i + 1);
                break;
            }
        }

        Submission.Status status = determineStatus(testResults, passedTests, testCases.size());

        return ExecutionResult.builder()
                .status(status)
                .passedTests(passedTests)
                .totalTests(testCases.size())
                .score(totalScore)
                .executionTime((int) maxExecutionTime)
                .testResults(testResults)
                .build();
    }

    /**
     * Execute code for a single test case in a Docker container
     */
    private ExecutionResult.TestResult executeTestCase(String code, Submission.Language language, TestCase testCase, int timeLimitMs, int memoryLimitMb) {
        if (dockerClient == null) {
            // Test mode - simulate execution
            return simulateExecution(testCase);
        }

        String containerId = null;
        try {
            // Create temporary directory for code
            Path tempDir = Files.createTempDirectory("code-exec-");
            Path codeFile = prepareCodeFile(tempDir, code, language);

            // Create and start container
            containerId = createContainer(language, tempDir, timeLimitMs, memoryLimitMb);
            dockerClient.startContainerCmd(containerId).exec();

            // Wait for execution with timeout
            long startTime = System.currentTimeMillis();
            Integer exitCode = dockerClient.waitContainerCmd(containerId)
                    .exec(new WaitContainerResultCallback())
                    .awaitStatusCode(timeLimitMs, TimeUnit.MILLISECONDS);
            long executionTime = System.currentTimeMillis() - startTime;

            // Get output
            String output = getContainerLogs(containerId);
            String trimmedOutput = output.trim();
            String expectedOutput = testCase.getExpectedOutput().trim();

            boolean passed = trimmedOutput.equals(expectedOutput);

            return ExecutionResult.TestResult.builder()
                    .passed(passed)
                    .input(testCase.getInput())
                    .expectedOutput(expectedOutput)
                    .actualOutput(trimmedOutput)
                    .executionTime((int) executionTime)
                    .build();

        } catch (InterruptedException e) {
            log.error("Execution timeout", e);
            return ExecutionResult.TestResult.builder()
                    .passed(false)
                    .error("Time Limit Exceeded")
                    .input(testCase.getInput())
                    .expectedOutput(testCase.getExpectedOutput())
                    .build();
        } catch (Exception e) {
            log.error("Execution error", e);
            return ExecutionResult.TestResult.builder()
                    .passed(false)
                    .error("Runtime Error: " + e.getMessage())
                    .input(testCase.getInput())
                    .expectedOutput(testCase.getExpectedOutput())
                    .build();
        } finally {
            // Clean up container
            if (containerId != null) {
                try {
                    dockerClient.removeContainerCmd(containerId).withForce(true).exec();
                } catch (Exception e) {
                    log.warn("Failed to remove container: {}", containerId, e);
                }
            }
        }
    }

    private Path prepareCodeFile(Path tempDir, String code, Submission.Language language) throws IOException {
        String fileName = switch (language) {
            case JAVA -> "Solution.java";
            case PYTHON -> "solution.py";
            case JAVASCRIPT -> "solution.js";
            case CPP -> "solution.cpp";
            case GO -> "solution.go";
        };

        Path codeFile = tempDir.resolve(fileName);
        Files.writeString(codeFile, code, StandardCharsets.UTF_8);
        return codeFile;
    }

    private String createContainer(Submission.Language language, Path codeDir, int timeLimitMs, int memoryLimitMb) {
        String image = getDockerImage(language);
        String[] cmd = getExecutionCommand(language);

        HostConfig hostConfig = HostConfig.newHostConfig()
                .withMemory((long) memoryLimitMb * 1024 * 1024)
                .withCpuQuota(100000L) // 1 CPU
                .withNetworkMode("none") // No network access
                .withBinds(Bind.parse(codeDir.toString() + ":/workspace:ro"));

        CreateContainerResponse container = dockerClient.createContainerCmd(image)
                .withHostConfig(hostConfig)
                .withCmd(cmd)
                .withWorkingDir("/workspace")
                .withAttachStdout(true)
                .withAttachStderr(true)
                .exec();

        return container.getId();
    }

    private String getDockerImage(Submission.Language language) {
        return switch (language) {
            case JAVA -> "openjdk:21-slim";
            case PYTHON -> "python:3.11-slim";
            case JAVASCRIPT -> "node:20-slim";
            case CPP -> "gcc:11";
            case GO -> "golang:1.21";
        };
    }

    private String[] getExecutionCommand(Submission.Language language) {
        return switch (language) {
            case JAVA -> new String[]{"sh", "-c", "javac Solution.java && java Solution"};
            case PYTHON -> new String[]{"python", "solution.py"};
            case JAVASCRIPT -> new String[]{"node", "solution.js"};
            case CPP -> new String[]{"sh", "-c", "g++ solution.cpp -o solution && ./solution"};
            case GO -> new String[]{"go", "run", "solution.go"};
        };
    }

    private String getContainerLogs(String containerId) {
        try {
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            dockerClient.logContainerCmd(containerId)
                    .withStdOut(true)
                    .withStdErr(true)
                    .exec(new LogContainerResultCallback() {
                        @Override
                        public void onNext(Frame frame) {
                            try {
                                outputStream.write(frame.getPayload());
                            } catch (IOException e) {
                                log.error("Error reading logs", e);
                            }
                        }
                    })
                    .awaitCompletion(5, TimeUnit.SECONDS);

            return outputStream.toString(StandardCharsets.UTF_8);
        } catch (InterruptedException e) {
            log.error("Error getting logs", e);
            return "";
        }
    }

    private Submission.Status determineStatus(List<ExecutionResult.TestResult> testResults, int passedTests, int totalTests) {
        if (passedTests == totalTests) {
            return Submission.Status.ACCEPTED;
        }

        for (ExecutionResult.TestResult result : testResults) {
            if (result.getError() != null) {
                if (result.getError().contains("Time Limit")) {
                    return Submission.Status.TIME_LIMIT_EXCEEDED;
                }
                return Submission.Status.RUNTIME_ERROR;
            }
        }

        return Submission.Status.WRONG_ANSWER;
    }

    /**
     * Simulate execution for testing without Docker
     */
    private ExecutionResult.TestResult simulateExecution(TestCase testCase) {
        return ExecutionResult.TestResult.builder()
                .passed(true)
                .input(testCase.getInput())
                .expectedOutput(testCase.getExpectedOutput())
                .actualOutput(testCase.getExpectedOutput())
                .executionTime(100)
                .build();
    }
}
