-- Sample data for testing the LeetCode Competition Platform

-- Insert sample problems
INSERT INTO problems (id, title, description, difficulty, time_limit, memory_limit, starter_code, created_at, updated_at)
VALUES
(1, 'Two Sum',
 'Given an array of integers nums and an integer target, return indices of the two numbers such that they add up to target.',
 'EASY', 3000, 256,
 'public int[] twoSum(int[] nums, int target) {\n    // Your code here\n    return new int[]{0, 0};\n}',
 NOW(), NOW()),

(2, 'Reverse String',
 'Write a function that reverses a string. The input string is given as an array of characters.',
 'EASY', 2000, 128,
 'public void reverseString(char[] s) {\n    // Your code here\n}',
 NOW(), NOW()),

(3, 'Merge Sorted Arrays',
 'Given two sorted integer arrays nums1 and nums2, merge nums2 into nums1 as one sorted array.',
 'MEDIUM', 5000, 256,
 'public void merge(int[] nums1, int m, int[] nums2, int n) {\n    // Your code here\n}',
 NOW(), NOW()),

(4, 'Binary Tree Maximum Path Sum',
 'A path in a binary tree is a sequence of nodes where each pair of adjacent nodes has an edge. Find the maximum path sum.',
 'HARD', 8000, 512,
 'public int maxPathSum(TreeNode root) {\n    // Your code here\n    return 0;\n}',
 NOW(), NOW());

-- Insert tags
INSERT INTO problem_tags (problem_id, tag) VALUES
(1, 'Array'),
(1, 'Hash Table'),
(2, 'String'),
(2, 'Two Pointers'),
(3, 'Array'),
(3, 'Two Pointers'),
(3, 'Sorting'),
(4, 'Tree'),
(4, 'Depth-First Search'),
(4, 'Dynamic Programming');

-- Insert test cases for Two Sum
INSERT INTO test_cases (id, problem_id, input, expected_output, is_hidden, points)
VALUES
(1, 1, '[2,7,11,15]\n9', '[0,1]', false, 10),
(2, 1, '[3,2,4]\n6', '[1,2]', false, 10),
(3, 1, '[3,3]\n6', '[0,1]', true, 20);

-- Insert test cases for Reverse String
INSERT INTO test_cases (id, problem_id, input, expected_output, is_hidden, points)
VALUES
(4, 2, 'hello', 'olleh', false, 15),
(5, 2, 'Hannah', 'hannaH', false, 15),
(6, 2, 'racecar', 'racecar', true, 20);

-- Insert a competition
INSERT INTO competitions (id, name, description, start_time, end_time, status, max_participants, created_at)
VALUES
(1, 'Weekly Contest #1', 'First weekly coding competition',
 NOW() - INTERVAL '1 hour', NOW() + INTERVAL '2 hours', 'ACTIVE', 10000, NOW()),

(2, 'Monthly Challenge', 'Monthly coding challenge with harder problems',
 NOW() + INTERVAL '1 day', NOW() + INTERVAL '8 days', 'UPCOMING', 50000, NOW());

-- Link problems to competition
INSERT INTO competition_problems (competition_id, problem_id)
VALUES
(1, 1),
(1, 2),
(1, 3),
(2, 3),
(2, 4);

-- Sample submissions (for testing)
INSERT INTO submissions (id, user_id, problem_id, competition_id, code, language, status, execution_time, memory_used, score, passed_tests, total_tests, submitted_at, completed_at)
VALUES
(1, 1, 1, 1, 'public class Solution { ... }', 'JAVA', 'ACCEPTED', 150, 1024, 40, 3, 3, NOW() - INTERVAL '30 minutes', NOW() - INTERVAL '29 minutes'),
(2, 2, 1, 1, 'def two_sum(nums, target): ...', 'PYTHON', 'ACCEPTED', 120, 512, 40, 3, 3, NOW() - INTERVAL '25 minutes', NOW() - INTERVAL '24 minutes'),
(3, 3, 1, 1, 'function twoSum(nums, target) { ... }', 'JAVASCRIPT', 'WRONG_ANSWER', 80, 256, 20, 2, 3, NOW() - INTERVAL '20 minutes', NOW() - INTERVAL '19 minutes'),
(4, 1, 2, 1, 'public class Solution { ... }', 'JAVA', 'ACCEPTED', 100, 768, 50, 3, 3, NOW() - INTERVAL '15 minutes', NOW() - INTERVAL '14 minutes'),
(5, 4, 1, 1, '#include <iostream> ...', 'CPP', 'TIME_LIMIT_EXCEEDED', 3001, 2048, 0, 0, 3, NOW() - INTERVAL '10 minutes', NOW() - INTERVAL '9 minutes');

-- Update sequences
SELECT setval('problems_id_seq', (SELECT MAX(id) FROM problems));
SELECT setval('test_cases_id_seq', (SELECT MAX(id) FROM test_cases));
SELECT setval('competitions_id_seq', (SELECT MAX(id) FROM competitions));
SELECT setval('submissions_id_seq', (SELECT MAX(id) FROM submissions));
