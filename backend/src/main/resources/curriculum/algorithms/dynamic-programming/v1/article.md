
# What is Dynamic Programming?

Dynamic Programming (DP) is a problem-solving method where you break a big problem into smaller parts, solve those smaller parts once, and store their answers so you never repeat work.

DP works best when a problem has two qualities:

- **Overlapping subproblems**: the same small tasks appear again and again.
- **Optimal substructure**: the best solution to the full problem can be built from the best solutions to its smaller pieces.

DP is not a new algorithm - it is a way of thinking. You usually begin with a slow recursive or brute-force idea, then convert it into a fast approach by **recording earlier results** instead of recomputing them.

---

# Basics

Most DP problems follow the same steps:

1. Define your subproblem precisely - what does `dp[i]` or `dp[i][j]` represent?
2. Write the recurrence - how a larger answer depends on smaller ones.
3. Choose top-down (recursion + memo) or bottom-up (iteration).
4. Choose storage (array, map, or table).
5. Fill the DP table carefully, usually from small states to big ones.
6. The final answer is often `dp[n]` or `dp[n][m]`.

You don’t need to memorize formulas. You only need to ask:

- **What decision am I making at each step?**
- **How does that decision depend on smaller decisions?**

Everything in DP comes back to these two questions.

---

# Common Patterns

Although DP can look different from problem to problem, most real interview questions come from a small number of patterns.
These patterns appear so often because they describe the natural ways problems break into smaller parts.
Below are the most frequently asked DP patterns in real Big Tech interviews, with simple explanations and examples.

---

## 1. 1D DP

This pattern appears when the answer for position `i` only depends on earlier positions like `0…i-1`.

You usually write something like:

- `dp[i] = best answer up to i`
- `dp[i] = number of ways to reach i`
- `dp[i] = minimum cost to reach i`

Typical problems:

- [**Fibonacci Number**](https://leetcode.com/problems/fibonacci-number/)
- [**Climbing Stairs**](https://leetcode.com/problems/climbing-stairs/)
- [**House Robber**](https://leetcode.com/problems/house-robber/)
- [**Coin Change**](https://leetcode.com/problems/coin-change/)

Please deep dive into the Editorial section on LeetCode 😉.

---

## 2. 2D DP

Use this when your state depends on two variables, such as two positions in strings, or index + capacity.

Common shapes:

- `dp[i][j] = result comparing A[0..i] and B[0..j]`
- `dp[i][c] = best value using first i items with capacity c`

Typical problems:

- [**Longest Common Subsequence**](https://leetcode.com/problems/longest-common-subsequence/)
- [**Edit Distance**](https://leetcode.com/problems/edit-distance/description/)
- [**0/1 Knapsack (LeetCode variant: Partition Equal Subset Sum)**](https://leetcode.com/problems/partition-equal-subset-sum/)
- [**Palindromic Substrings**](https://leetcode.com/problems/palindromic-substrings/)

---

## 3. State-Machine / Multi-State DP

Sometimes the result depends not only on the index but also on a **state** - such as whether you are holding a stock, how many operations remain, or which mode you are in.

The structure is usually:

`dp[i][state]`

Typical problems:

- [**Best Time to Buy and Sell Stock II**](https://leetcode.com/problems/best-time-to-buy-and-sell-stock-ii/description/)
- [**Best Time to Buy and Sell Stock with Cooldown**](https://leetcode.com/problems/best-time-to-buy-and-sell-stock-with-cooldown/description/)
- [**Best Time to Buy and Sell Stock with Transaction Fee**](https://leetcode.com/problems/best-time-to-buy-and-sell-stock-with-transaction-fee/description/)

---

## 4. Interval DP (segments like [l..r])

Use this when the answer for a segment depends on results from smaller segments inside it.

Common shape:

```
dp[l][r] = best result for interval l..r
```

**Typical problems:**

- [**Burst Balloons**](https://leetcode.com/problems/burst-balloons/)
- [**Minimum Cost to Merge Stones**](https://leetcode.com/problems/minimum-cost-to-merge-stones/)
- [**Longest Palindromic Substring**](https://leetcode.com/problems/longest-palindromic-substring/)

**Why interviews ask this:**

It checks whether you can reason about DP over intervals, which is more complex than simple linear DP.

---

## 5. Bitmask DP (subset-based)

Use this when your state represents a **subset** of items.

A bitmask compactly stores which items are included.

Common shapes:

```
dp[mask]
dp[mask][i] = best value ending at i with visited set mask

```

**Typical problems:**

- [**Partition to K Equal Sum Subsets**](https://leetcode.com/problems/partition-to-k-equal-sum-subsets/)
- [**Minimum Number of Increments on Subarrays to Form a Target Array**](https://leetcode.com/problems/minimum-number-of-increments-on-subarrays-to-form-a-target-array/) *(subset transitions, closest to bitmask DP)*

**Why interviews ask this:**

Appears in advanced interviews at Google, Meta, etc., when subsets or combinations determine the answer.

---

## 6. Tree DP

Use when the input is a tree.

Run DFS, compute results for subtrees, and combine results back to the parent.

Common shapes:

```
dp[node] = answer for subtree rooted at node
dp[node][state] = answer depending on choices made
```

**Typical problems:**

- [**House Robber III**](https://leetcode.com/problems/house-robber-iii/)
- [**Binary Tree Maximum Path Sum**](https://leetcode.com/problems/binary-tree-maximum-path-sum/)
- [**Count Good Nodes in a Binary Tree**](https://leetcode.com/problems/count-good-nodes-in-binary-tree/)

**Why interviews ask this:**

It tests your ability to handle recursion, combine child results, and reason about hierarchical data.

---

## 7. Digit DP

Used when counting numbers with digit-level constraints, typically from 0 to N.

Common shape:

```
dp[pos][tight][sum][...]
```

**Typical problems:**

- [**Count Numbers with Unique Digits**](https://leetcode.com/problems/count-numbers-with-unique-digits/)
- [**Numbers With Repeated Digits**](https://leetcode.com/problems/numbers-with-repeated-digits/)

**Why interviews ask this:**

Rare, but it tests advanced DP modeling and careful handling of constraints across multiple dimensions.

---

# Wrapping Up

Dynamic Programming becomes far easier once you recognize these patterns.

Most interview questions fit into one of them, and once you see which structure the problem belongs to, the solution usually becomes clear.

DP is simply the practice of:

- breaking decisions into smaller ones,
- connecting those smaller decisions,
- and storing results so you never repeat work.

With enough practice, these patterns form a clear map that guides you through almost any DP problem.
