
# 🔄 What is Backtracking? (Step-by-Step Deep Dive)

Imagine you’re a **maze explorer** 🏰, tasked with finding a treasure hidden somewhere inside. Every time you reach a **fork in the path**, you have to **choose carefully**, but you’re allowed to **backtrack** if a path leads to a dead end. This careful, step-by-step exploration with the freedom to undo moves is exactly what **backtracking** is in computer science.

Backtracking is a **problem-solving strategy** used to explore **all possible configurations** of a problem **systematically**, abandoning paths that cannot possibly lead to a valid solution. It’s like a **guided brute-force** that **prunes bad paths early**, making otherwise huge problems manageable.

Backtracking is commonly used in:

- Puzzles (Sudoku, N-Queens)
- Permutations and combinations
- Subset generation
- Maze or graph path finding
- Constraint satisfaction problems

---

## Step-by-Step Breakdown

To solve a backtracking problem, you can **follow a structured approach**:

### Step 1: Understand the Problem

- Identify the **decision points** (choices at each step).

    Example: In N-Queens, each row is a decision point where you place a queen in one of the columns.

- Define **constraints** that make a partial solution invalid.

    Example: No two queens should attack each other.


### Step 2: Define a Recursive Function

Your recursive function should represent **one step of the exploration**.

- **Input:** current state (partial solution, position, remaining choices)
- **Goal:** reach a valid complete solution or stop if impossible

**Template:**

```java
void backtrack(State current) {
    if (isComplete(current)) {
        saveSolution(current);
        return;
    }
    for (Choice c : possibleChoices(current)) {
        if (isValid(current, c)) {
            makeChoice(current, c);
            backtrack(current);
            undoChoice(current, c); // backtrack
        }
    }
}
```

---

### Step 3: Choose → Explore → Unchoose

1. **Choose:** Pick a candidate to extend the solution.

    Example: Add a number to the current subset or place a queen.

2. **Explore:** Recursively attempt to continue with the new choice.
3. **Unchoose / Backtrack:** Undo the choice to try the next candidate.

**Visualization:**

```
Start: []
Choose 1 → [1]
   Explore row 1
       Choose 2 → [1,2]
           Explore row 2
               Choose 3 → [1,2,3] ✅
           Backtrack → [1,2]
       Backtrack → [1]
   Choose 3 → [1,3] ✅
Backtrack → []
Choose 2 → [2]
   Choose 3 → [2,3] ✅
Backtrack → []
Choose 3 → [3] ✅
```

---

### Step 4: Prune Early

- If a partial solution **cannot lead to a valid complete solution**, stop exploring that branch immediately.
- This is key to efficiency; it **avoids exploring invalid paths**.

Example: In N-Queens, if placing a queen causes a conflict, skip that column immediately.

---

### Step 5: Save Valid Solutions

- Once a complete solution is reached (base case of recursion), **store it**.
- Example: Add a copy of the subset, permutation, or board configuration to the results list.

---

### Step 6: Iterate All Options

- Backtracking systematically tries all **remaining choices** at each decision point.
- Once all choices are exhausted, the recursion naturally unwinds to previous steps.

---

## Example 1: Generating All Subsets

We want **all subsets** of `[1, 2, 3]`.

### Step 1: Identify Decision Points

- Each element can be **included or excluded**.
- The decision points are **indices in the array**.

### Step 2: Visualize the Recursion Tree

```
Start: []
Index 0: Include 1 → [1]
  Index 1: Include 2 → [1,2]
      Index 2: Include 3 → [1,2,3] ✅
      Index 2: Exclude 3 → [1,2] ✅
  Index 1: Exclude 2 → [1]
      Index 2: Include 3 → [1,3] ✅
      Index 2: Exclude 3 → [1] ✅
Index 0: Exclude 1 → []
  Index 1: Include 2 → [2]
      Index 2: Include 3 → [2,3] ✅
      Index 2: Exclude 3 → [2] ✅
  Index 1: Exclude 2 → []
      Index 2: Include 3 → [3] ✅
      Index 2: Exclude 3 → [] ✅
```

### Step 3: Explain Each Step

1. Start with `[]`.
2. Include `1` → `[1]`, move to index 1.
3. Include `2` → `[1,2]`, move to index 2.
4. Include `3` → `[1,2,3]`, save it.
5. Backtrack: remove `3` → `[1,2]`, try excluding `3`, save `[1,2]`.
6. Backtrack: remove `2` → `[1]`, include/exclude `3` → `[1,3]` and `[1]`.
7. Backtrack: remove `1` → `[]`, repeat for elements 2 and 3.
8. Result: `[[], [1], [1,2], [1,3], [2], [2,3], [3]]`.

---

## Example 2: N-Queens

Place **N queens** on an N×N board so that no two queens attack each other.

### Step 1: Decision Points

- Each **row** is a decision point.
- Choices: column to place a queen.
- Constraint: **no two queens in the same column, row, or diagonal**.

### Step 2: Visualize Row-by-Row Choices (4×4 Board)

```
Row 0: Place queen in col 0 → [Q _ _ _]
   Row 1: col 0 ❌ conflict
           col 1 ❌ conflict
           col 2 ✅ [Q _ Q _]
   Row 2: continue recursively...
Row 0: col 1 → ...
```

### Step 3: Explain the Recursive Flow

1. Start with row 0.
2. Try each column:
    - If valid, place queen and go to next row.
    - If invalid, skip (prune branch).
3. Repeat until row N-1.
4. When a valid placement for all rows is found, **save solution**.
5. **Backtrack** to previous row to try alternative columns.

**Key Insight:** The recursion tree explores **all possible placements**, pruning invalid ones early to avoid unnecessary work.

---

## Complexity

| Problem Type | Time Complexity | Space Complexity |
| --- | --- | --- |
| Subsets / Permutations | O(2^N) / O(N!) | O(N) recursion stack |
| N-Queens | O(N!) | O(N^2) board / O(N) recursion stack |
| General Backtracking | Depends on branching factor & depth | O(depth of recursion) |

> Efficiency comes from pruning invalid paths early.
>

---

## 🔄 Backtracking vs. Recursion

Backtracking and recursion are **closely related**, but they serve **different purposes** in problem solving. Understanding their differences helps you **choose the right approach** for combinatorial and search problems.

---

### 1. Recursion: The Foundation

**Recursion** is a technique where a function **calls itself** to solve smaller instances of a problem.

- **Key Idea:** Solve a problem by **breaking it into subproblems**.
- **Use Case:** Any problem that can be naturally divided into **similar smaller problems**, e.g., factorial, Fibonacci, tree traversal.

**Example:** Calculating factorial recursively:

```java
int factorial(int n) {
    if (n == 0) return 1;
    return n * factorial(n - 1);
}
```

- Recursion is **straightforward** when the problem has a **single solution path**.
- No explicit “undoing” of choices is needed.

---

### 2. Backtracking: Recursion with Choices

**Backtracking** is a **specialized form of recursion** used for **exploring all possible options** in a problem, **discarding invalid paths along the way**.

- **Key Idea:** Make a choice → recursively explore → **undo the choice** → try next option.
- **Use Case:** Problems with **multiple possible solutions**, e.g., puzzles, permutations, N-Queens, subset generation.

**Example:** Generating subsets (backtracking):

```java
void generateSubsets(List<Integer> nums, List<Integer> path, int index, List<List<Integer>> result) {
    result.add(new ArrayList<>(path));
    for (int i = index; i < nums.size(); i++) {
        path.add(nums.get(i));          // choose
        generateSubsets(nums, path, i+1, result);  // explore
        path.remove(path.size()-1);     // backtrack
    }
}
```

**Difference from pure recursion:**

- Backtracking **explicitly undoes choices** to explore alternative paths.
- Recursion without backtracking often **doesn’t explore multiple paths**; it solves a **single solution**.

## Practice Problems

### 🐉 Easy

### 🦧 Medium

1. [78. Subsets](https://leetcode.com/problems/subsets/)
2. [46. Permutations](https://leetcode.com/problems/permutations/)
3. [39. Combination Sum](https://leetcode.com/problems/combination-sum/)
4. [79. Word Search](https://leetcode.com/problems/word-search/description/)

### 🐲 Hard

1. [37. Sudoku Solver](https://leetcode.com/problems/sudoku-solver/)
2. [51. N-Queens](https://leetcode.com/problems/n-queens/)
3. [212. Word Search II](https://leetcode.com/problems/word-search-ii/)

---

# 🎯 Wrapping Up

Backtracking is about **structured exploration, choice, recursion, and undoing decisions**:

- Break problems into **decision points**.
- Implement **choose → explore → unchoose**.
- **Prune invalid paths early** to reduce unnecessary work.
- Recursion naturally **manages the stack of choices**.
- Powers solutions for **subsets, permutations, puzzles, mazes, and constraints**.

Mastering the **step-by-step breakdown** lets you tackle **complex combinatorial problems** systematically, turning overwhelming possibilities into manageable, structured explorations.