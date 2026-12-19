from fastapi.testclient import TestClient

from app.main import app

client = TestClient(app)


def test_health():
    resp = client.get("/health")
    assert resp.status_code == 200
    assert resp.json() == {"status": "ok"}


def test_critique_java_two_sum():
    payload = {
        "solutionId": 1,
        "problemTitle": "Two Sum",
        "dsaPattern": "Arrays & Hashing",
        "sourceCode": """
class Solution {
    public int[] twoSum(int[] nums, int target) {
        Map<Integer, Integer> seen = new HashMap<>();
        for (int i = 0; i < nums.length; i++) {
            int need = target - nums[i];
            if (seen.containsKey(need)) return new int[]{seen.get(need), i};
            seen.put(nums[i], i);
        }
        return new int[]{};
    }
}
""",
    }
    resp = client.post("/api/v1/critique", json=payload)
    assert resp.status_code == 200
    body = resp.json()
    assert body["timeComplexity"] == "O(n)"
    assert body["spaceComplexity"] == "O(n)"
    assert len(body["edgeCases"]) >= 1
    assert "followUpProblem" in body
