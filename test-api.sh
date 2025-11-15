#!/bin/bash

# Color codes for output
GREEN='\033[0;32m'
BLUE='\033[0;34m'
RED='\033[0;31m'
NC='\033[0m' # No Color

API_URL="http://localhost:8080"

echo -e "${BLUE}========================================${NC}"
echo -e "${BLUE}LeetCode Competition Platform API Tests${NC}"
echo -e "${BLUE}========================================${NC}\n"

# Test 1: Create a Problem
echo -e "${GREEN}Test 1: Creating a problem...${NC}"
PROBLEM_RESPONSE=$(curl -s -X POST $API_URL/api/problems \
  -H "Content-Type: application/json" \
  -d '{
    "title": "Two Sum",
    "description": "Given an array of integers nums and an integer target, return indices of the two numbers that add up to target.",
    "difficulty": "EASY",
    "tags": ["Array", "Hash Table"],
    "timeLimit": 3000,
    "memoryLimit": 256,
    "testCases": [
      {
        "input": "[2,7,11,15]\n9",
        "expectedOutput": "[0,1]",
        "isHidden": false,
        "points": 10
      },
      {
        "input": "[3,2,4]\n6",
        "expectedOutput": "[1,2]",
        "isHidden": false,
        "points": 10
      }
    ],
    "starterCode": "public int[] twoSum(int[] nums, int target) {\n    // Your code here\n}"
  }')

PROBLEM_ID=$(echo $PROBLEM_RESPONSE | grep -o '"id":[0-9]*' | grep -o '[0-9]*')
echo -e "Problem created with ID: ${PROBLEM_ID}\n"

# Test 2: Get Problem
echo -e "${GREEN}Test 2: Fetching problem ${PROBLEM_ID}...${NC}"
curl -s $API_URL/api/problems/$PROBLEM_ID | jq '.'
echo -e "\n"

# Test 3: List All Problems
echo -e "${GREEN}Test 3: Listing all problems...${NC}"
curl -s "$API_URL/api/problems?page=0&size=10" | jq '.content[] | {id, title, difficulty}'
echo -e "\n"

# Test 4: Submit Code (Java)
echo -e "${GREEN}Test 4: Submitting Java solution...${NC}"
SUBMISSION_RESPONSE=$(curl -s -X POST $API_URL/api/submissions \
  -H "Content-Type: application/json" \
  -d "{
    \"userId\": 1,
    \"problemId\": $PROBLEM_ID,
    \"competitionId\": 1,
    \"language\": \"JAVA\",
    \"code\": \"public class Solution { public static void main(String[] args) { System.out.println(\\\"[0,1]\\\"); } }\"
  }")

SUBMISSION_ID=$(echo $SUBMISSION_RESPONSE | grep -o '"id":[0-9]*' | grep -o '[0-9]*')
echo -e "Submission created with ID: ${SUBMISSION_ID}\n"

# Test 5: Check Submission Status
echo -e "${GREEN}Test 5: Checking submission status...${NC}"
echo -e "Waiting for execution (5 seconds)..."
sleep 5

curl -s $API_URL/api/submissions/$SUBMISSION_ID | jq '.'
echo -e "\n"

# Test 6: Submit Python Solution
echo -e "${GREEN}Test 6: Submitting Python solution...${NC}"
PYTHON_SUBMISSION=$(curl -s -X POST $API_URL/api/submissions \
  -H "Content-Type: application/json" \
  -d "{
    \"userId\": 2,
    \"problemId\": $PROBLEM_ID,
    \"competitionId\": 1,
    \"language\": \"PYTHON\",
    \"code\": \"print('[1,2]')\"
  }")

PYTHON_SUBMISSION_ID=$(echo $PYTHON_SUBMISSION | grep -o '"id":[0-9]*' | grep -o '[0-9]*')
echo -e "Python submission created with ID: ${PYTHON_SUBMISSION_ID}\n"

sleep 5

# Test 7: Get User Submissions
echo -e "${GREEN}Test 7: Fetching user 1 submissions...${NC}"
curl -s "$API_URL/api/submissions/user/1?page=0&size=10" | jq '.content[] | {id, status, language, score}'
echo -e "\n"

# Test 8: Get Leaderboard
echo -e "${GREEN}Test 8: Fetching competition leaderboard...${NC}"
curl -s $API_URL/api/leaderboard/competition/1/top/10 | jq '.'
echo -e "\n"

# Test 9: Get User Rank
echo -e "${GREEN}Test 9: Fetching user 1 rank...${NC}"
curl -s $API_URL/api/leaderboard/competition/1/user/1
echo -e "\n\n"

echo -e "${BLUE}========================================${NC}"
echo -e "${BLUE}All tests completed!${NC}"
echo -e "${BLUE}========================================${NC}"
