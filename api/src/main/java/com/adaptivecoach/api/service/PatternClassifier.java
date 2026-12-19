package com.adaptivecoach.api.service;

import java.util.Locale;

public final class PatternClassifier {
    private PatternClassifier() {}

    public static String inferPattern(String filePath, String sourceCode) {
        String text = (filePath + "\n" + sourceCode).toLowerCase(Locale.ROOT);

        if (text.contains("dp[") || text.contains("dp =") || text.contains("memo") || text.contains("knapsack")
                || text.contains("climbstairs") || text.contains("climb-stairs") || text.contains("dynamic")
                || text.contains("coinchange") || text.contains("coin-change") || text.contains("subsequence")) {
            return "Dynamic Programming";
        }
        if (text.contains("treenode") || text.matches("(?s).*\\bbst\\b.*") || text.contains("inorder")
                || text.contains("preorder") || text.contains("root.left") || text.contains("root.right")) {
            return "Trees & BST";
        }
        if (text.contains("adj") || text.contains("visited") || text.matches("(?s).*\\b(bfs|dfs)\\b.*")
                || text.contains("topological") || text.contains("union") || text.contains("dijkstra")
                || text.contains("numislands") || text.contains("graph")) {
            return "Graphs & Traversal";
        }
        if (text.contains("backtrack") || text.contains("subsets") || text.contains("permute")
                || text.contains("combination") || text.contains("nqueens")) {
            return "Backtracking";
        }
        if (text.contains("priorityqueue") || text.contains("heap") || text.contains("kthlargest")) {
            return "Heap / Priority Queue";
        }
        if (text.contains("sliding") || (text.contains("window") && text.contains("left"))
                || text.contains("maxslidingwindow") || text.contains("lengthoflongestsubstring")) {
            return "Sliding Window";
        }
        if ((text.contains("mid") && text.contains("low") && text.contains("high"))
                || text.contains("binarysearch") || text.contains("searchrange")) {
            return "Binary Search";
        }
        if (text.contains("stack") || text.contains("deque") || text.contains("monotonic")
                || text.contains("isvalid") || text.contains("dailytemperatures")) {
            return "Stack & Monotonic";
        }
        if ((text.contains("left") && text.contains("right") && text.contains("while"))
                || text.contains("twosumii") || text.contains("maxarea") || text.contains("3sum")) {
            return "Two Pointers";
        }
        return "Arrays & Hashing";
    }

    public static String deriveProblemTitle(String filePath) {
        String name = filePath.replace('\\', '/');
        int slash = name.lastIndexOf('/');
        if (slash >= 0) {
            name = name.substring(slash + 1);
        }
        name = name.replaceFirst("\\.java$", "");
        name = name.replaceFirst("^\\d+[-_.]*", "");
        String[] parts = name.split("[-_]+");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p.isBlank()) continue;
            // Split camelCase boundaries slightly for readability
            String spaced = p.replaceAll("([a-z])([A-Z])", "$1 $2");
            if (!sb.isEmpty()) sb.append(' ');
            sb.append(Character.toUpperCase(spaced.charAt(0))).append(spaced.substring(1));
        }
        return sb.isEmpty() ? filePath : sb.toString();
    }
}
