
---

> ***This document is the company's private property; please don’t share it with anyone 🫂***
>

---

# Understanding Time Complexity

Time complexity is a way to measure how the runtime of an algorithm changes as the size of its input grows. It’s one of the most important tools for predicting and comparing algorithm performance before running any code.

In practice, **time complexity** allows you to answer the question:

> “If my dataset doubles in size, will my code take twice as long, ten times as long, or barely longer at all?”
>

This measurement is typically expressed in **Big O notation**, which abstracts away machine-dependent details and focuses on *growth rates*.

# Big O Notation

**Big O Notation** is a standardized way to describe the *upper bound* (worst-case scenario) of an algorithm’s runtime or space usage.

It’s called “Big O” because it’s written like `O(f(N))`, where:

- **O** = “Order of” (growth rate)
- **f(N)** = a mathematical function describing how the runtime scales with the input size **N**

## Why Big O Matters

1. **Machine-Independent:** Works regardless of CPU, RAM, or compiler.
2. **Scales with Input:** Lets you predict performance for large datasets.
3. **Compares Algorithms:** You can decide between two approaches without needing to test them on massive data.

## Types of Case Analysis

- **Worst case:** Maximum time/space an algorithm could require.
- **Average case:** Expected time/space for random input.
- **Best case:** Minimum possible time/space.

In Big O analysis, we usually focus on **worst case** to ensure we’re ready for the most demanding scenario.

👉 If you want details on best and average cases, read [this article](https://www.geeksforgeeks.org/worst-average-and-best-case-analysis-of-algorithms/).

## Big O General Rules

1. **Ignore constants** - `O(5N)` simplifies to `O(N)`. Multiplying by a constant doesn’t change growth behavior.
2. **Drop lower-order terms** - `O(N^2 + N)` becomes `O(N^2)` because the slower-growing part becomes irrelevant for large N.
3. **Handle multiple independent variables separately** - For example:
    - `O(N) + O(M^2)` → **not** `O(M^2)`; keep them separate since N and M are different inputs.

## Common Big O Complexities with Examples

Here’s a quick table of common time complexities in ascending order of growth:

```
O(1) < O(log N) < O(√N) < O(N) < O(N log N) < O(N^2) < O(2^N) < O(N!)
```

### **1. Constant Time - `O(1)`**

Runs in the same time regardless of input size.

```python
array = [1, 2, 3, 4, 5]
print(array[0])
```

✅ Always one operation.

---

### **2. Logarithmic Time - `O(log N)`**

Typical in divide-and-conquer algorithms like **binary search**.

Each step halves the problem size.

📚 [Binary Search — Deep Dive](https://www.notion.so/Searching-1a4511342c8681b5a992edc97fc4fdec?pvs=21)

---

### **3. Square Root Time - `O(√N)`**

Example: Checking if a number is prime by testing divisors only up to its square root.

📚 [Prime Numbers](https://www.geeksforgeeks.org/prime-numbers/)

---

### **4. Linear Time - `O(N)`**

Time grows proportionally with input size.

```python
def print_all(arr):
    for item in arr:
        print(item)
```

---

### **5. Linearithmic Time - `O(N log N)`**

Common in efficient sorting algorithms like **merge sort** or **quicksort** (average case).

📚 [Sorting Algorithms Overview](https://www.notion.so/Sorting-1a4511342c86813dbfb5fa9ecbbca937?pvs=21)

---

### **6. Quadratic Time - `O(N^2)`**

Occurs with nested loops over the same dataset.

```python
def print_pairs(arr):
    for i in arr:
        for j in arr:
            print(i, j)
```

---

### **7. Exponential Time - `O(2^N)`**

Grows *extremely* fast. Example: naive recursion for Fibonacci.

```python
def fib(n):
    if n <= 1:
        return n
    return fib(n-1) + fib(n-2)

```

⚠️ Only feasible for very small N.

---

### **8. Factorial Time - `O(N!)`**

Example: Generating all permutations of a list.

Feasible only for tiny inputs.

## Worst Case vs. Amortized Time

---

When analyzing algorithms, one of the most important questions we ask is: **“How long can an operation take?”**

The answer isn’t always straightforward because there are *different ways* to measure time complexity. Two of the most common are **Worst-Case Time Complexity** and **Amortized Time Complexity**. While they both measure performance, they focus on different aspects and lead to different conclusions about how an algorithm behaves in practice.

### **Worst-Case Time Complexity** - The “Slowest Lap”

Worst-case analysis looks at the **maximum amount of time** an operation could possibly take for a given input size, regardless of how rare or unlikely that situation might be.

Think of it as timing the *slowest lap a race car could ever drive* - it might not happen often, but it’s the absolute upper bound.

This kind of analysis is especially important in **real-time systems**, where delays must be avoided at all costs. For example, air traffic control software or embedded systems in medical devices can’t afford occasional performance spikes.

**Example:**

Consider a **hash map lookup**.

- In most cases, retrieving a value by key is **O(1)** - constant time - because the key is converted to an index directly.
- But in the *worst case*, if all keys happen to collide into the same bucket, you’d have to scan through all the elements in that bucket. That’s **O(N)** time complexity - slow, but still the guaranteed maximum.

Worst-case analysis **guarantees** that the operation will never take longer than the stated bound, even under pathological conditions.

### **Amortized Time Complexity** - The “Average Lap Over the Season”

Amortized analysis is different. It doesn’t care about the single slowest operation; instead, it looks at the **average cost per operation** over a *sequence* of operations. The idea is that even if an individual operation is sometimes expensive, those rare slow moments are “spread out” over many cheap ones.

Think of it like a race season: some laps might be slower because of pit stops or rain, but if you look at the *average lap time across all races*, you get a more representative measure of performance.

**Example:**

Consider a **dynamic array** (like `ArrayList` in Java).

- Most insertions at the end are **O(1)** - just add the element.
- Occasionally, the array runs out of space and must be resized, which takes **O(N)** time to copy elements to a new array.
- However, this resizing happens rarely, and when you average the cost over a large number of insertions, the *amortized* cost per insertion is still **O(1)**.

This makes amortized analysis particularly useful for understanding **average, everyday performance** - especially for data structures and algorithms that occasionally need expensive maintenance work.

### **Putting It Together**

- **Worst-case** is about **guarantees**. It answers: *“What’s the slowest this could ever be?”*
- **Amortized** is about **typical usage over time**. It answers: *“If I do this a lot, what’s the average cost per operation?”*

When designing systems, the choice between these two perspectives depends on your priorities:

- If **consistency and predictability** are critical, focus on worst-case performance.
- If you care more about **practical, day-to-day speed** and can tolerate occasional spikes, amortized time might be the better measure.

In the end, both analyses are tools in the performance engineer’s toolbox - and knowing when to use each can make the difference between a system that’s theoretically fast and one that’s reliably fast.

# Wrapping Up

Let’s wrap this up. Time complexity is basically **a way to predict how slow or fast your code will get as the input grows**.

Here’s what’s important:

1. **Time complexity is all about growth**
    - Forget exact seconds - it depends on your computer, your language, or even your mood 😊.
    - Focus on how runtime **scales** with input size.
2. **Big O is your cheat code**
    - It tells you the **worst-case scenario**, like the absolute slowest your algorithm could ever be.
    - You can ignore small constants or slower-growing parts; what matters is the big picture as your data grows.
3. **Common patterns to know**
    - Please, remember these patterns: O(1), O(log N), O(√N), O(N), O(N log N), O(N^2), O(2^N), and O(N!).
4. **Worst-case vs. amortized**
    - Worst-case = “what’s the slowest this could ever go?” → good for super-critical stuff.
    - Amortized = “on average, over many operations, how much does it cost?” → real-world everyday performance.
5. **Pro tip**
    - Think worst-case for guarantees, amortized for everyday speed.
    - And remember: this isn’t just theory - it actually helps you **write faster, cleaner, smarter code**.

Basically, **understanding time complexity is like having a map before a road trip**. You’ll know where the traffic jams are, which routes are fast, and which ones to avoid entirely. 🚀

# Extra Materials

- [Big O Notation (O) Analysis](https://www.geeksforgeeks.org/analysis-algorithms-big-o-analysis/)
- [Big O Notation (O) Cheatsheet](https://www.bigocheatsheet.com/)
- [Amortized Analysis on Dynamic Array](https://www.naukri.com/code360/library/amortized-time-complexity-in-data-structures)