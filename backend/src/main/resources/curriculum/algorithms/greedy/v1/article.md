
## 💰 Greedy Algorithms: Taking the Best Step Every Time

Imagine you’re a **treasure hunter** 🏴‍☠️ exploring a vast cave full of **gold coins, jewels, and rare artifacts**. You want to collect as much value as possible, but your **bag has limited capacity**. You make a simple plan: **at every moment, take the most valuable item you can fit**. You don’t plan ahead; you just choose the **best available option right now**.

This strategy is the essence of a **greedy algorithm**: at each decision point, you make the **locally optimal choice**, hoping it will lead to a **globally optimal solution**.

Greedy algorithms are **intuitive, fast, and memory-efficient**, but they **only guarantee optimal solutions for certain types of problems**. If the problem is structured such that local decisions lead to global optimality, greedy algorithms excel; otherwise, they may fail.

---

## How Greedy Algorithms Work

Greedy algorithms follow a **step-by-step approach**:

1. **Sort or prioritize options** if necessary (e.g., by value, weight, end time).
2. **Pick the best available option** at the current step (the locally optimal choice).
3. **Update your state** according to the choice (e.g., remaining bag capacity, covered intervals).
4. **Repeat** until no more choices are left or the problem is solved.

The key mantra: **“Take what looks best now.”**

---

## Examples

### 1. Coin Change Problem (for specific denominations)

**Problem:** Make change for **63 cents** using coins **25¢, 10¢, 5¢, 1¢**, minimizing the number of coins.

**Greedy Approach:** Always take the **largest coin that fits**.

**Step-by-Step:**

1. Amount = 63 → largest coin ≤ 63 → 25 → remaining = 38
2. Amount = 38 → largest coin ≤ 38 → 25 → remaining = 13
3. Amount = 13 → largest coin ≤ 13 → 10 → remaining = 3
4. Amount = 3 → largest coin ≤ 3 → 1 → remaining = 2
5. Repeat → take two more 1¢ coins

**Coins used:** 25, 25, 10, 1, 1, 1 → total **6 coins**

**Java Implementation:**

```java
int[] coins = {25, 10, 5, 1};
int amount = 63;
List<Integer> result = new ArrayList<>();

for (int coin : coins) {
    while (amount >= coin) {
        amount -= coin;
        result.add(coin);
    }
}
System.out.println(result); // [25, 25, 10, 1, 1, 1]
```

**Note:** This works for canonical coin systems (like US coins). For other denominations, greedy may **fail to give the minimum number of coins**.

---

### 2. Activity Selection Problem (Interval Scheduling)

**Problem:** Attend the **maximum number of non-overlapping events** with given start and end times.

**Greedy Strategy:** Always pick the event that **ends earliest**.

**Step-by-Step:**

1. Events: [(1,4), (3,5), (0,6), (5,7), (3,8)]
2. Sort by **end time**: [(1,4), (3,5), (0,6), (5,7), (3,8)]
3. Pick (1,4) → next compatible: (5,7) → done
4. Maximum events attended = 2

**Java Implementation:**

```java
Arrays.sort(events, (a,b) -> a.end - b.end);
int count = 0, lastEnd = -1;
for (Event e : events) {
    if (e.start >= lastEnd) {
        count++;
        lastEnd = e.end;
    }
}
System.out.println("Max events: " + count);
```

**Key Idea:** Choosing the earliest-ending event **leaves more room for future events**, guaranteeing the global optimum.

---

### 3. Fractional Knapsack Problem

**Problem:** You have a bag of capacity **W** and items with weight and value. You can take **fractions of items**.

**Greedy Strategy:** Pick items in **descending order of value-to-weight ratio**.

**Step-by-Step:**

1. Items: [(value=60, weight=10), (value=100, weight=20), (value=120, weight=30)]
2. Capacity: 50
3. Ratios: 60/10=6, 100/20=5, 120/30=4
4. Pick full 10 from item 1 → value = 60, remaining capacity = 40
5. Pick full 20 from item 2 → value = 100, remaining capacity = 20
6. Take 20 from item 3 → fraction = 2/3 → value = 80
7. Total value = 60 + 100 + 80 = **240**

**Java Implementation:**

```java
Arrays.sort(items, (a,b) -> Double.compare(b.value/(double)b.weight, a.value/(double)a.weight));
double total = 0;
int capacity = 50;
for (Item item : items) {
    if (capacity >= item.weight) {
        total += item.value;
        capacity -= item.weight;
    } else {
        total += item.value * ((double)capacity / item.weight);
        break;
    }
}
System.out.println("Max value: " + total);
```

**Key Idea:** Taking items with the **highest value per unit weight** ensures the maximum total value.

---

## 3. Key Characteristics of Greedy Algorithms

- **Locally Optimal Choice:** Pick the best option at each step without reconsideration.
- **No Backtracking:** Decisions are **final**; once chosen, you move on.
- **Efficient:** Typically **O(n log n)** due to sorting or priority queues.
- **Optimality Depends on Problem:** Works only if **local choices lead to global optimum**.

---

## 4. Common Patterns in Greedy Problems

- **Interval Problems:** Pick **earliest finishing time**.
- **Sorting-Based Problems:** Sort by **value, weight, ratio, or other criteria**.
- **Priority Queues:** Dynamically pick the **best element** at each step.
- **Graph Algorithms:** Many graph problems use greedy choices:
    - **Dijkstra:** shortest path
    - **Prim / Kruskal:** minimum spanning tree

---

## 5. Practice Problems

### 🐉 Easy

1. [1221. Split a String in Balanced Strings](https://leetcode.com/problems/split-a-string-in-balanced-strings)
2. [455. Assign Cookies](https://leetcode.com/problems/assign-cookies)
3. [860. Lemonade Change](https://leetcode.com/problems/lemonade-change)
4. [1005. Maximize Sum Of Array After K Negations](https://leetcode.com/problems/maximize-sum-of-array-after-k-negations)

### 🦧 Medium

1. [406. Queue Reconstruction by Height](https://leetcode.com/problems/queue-reconstruction-by-height)
2. [435. Non-overlapping Intervals](https://leetcode.com/problems/non-overlapping-intervals)
3. [376. Wiggle Subsequence](https://leetcode.com/problems/wiggle-subsequence)
4. [1029. Two City Scheduling](https://leetcode.com/problems/two-city-scheduling)

### 🐲 Hard

1. [630. Course Schedule III](https://leetcode.com/problems/course-schedule-iii)

---

## 🎯 Wrapping Up

Greedy algorithms are **instant decision-makers**. They do not explore all possibilities; they **take the best step at each moment**, saving time and space.

- **Works best when:** Local choices lead to global optimum.
- **Fails when:** Short-term gain blocks the long-term best solution.

**Key Strategy:** **Sort → Prioritize → Pick → Repeat.**

Mastering greedy algorithms gives you **fast, elegant solutions** for optimization, scheduling, resource allocation, and many classical coding problems.