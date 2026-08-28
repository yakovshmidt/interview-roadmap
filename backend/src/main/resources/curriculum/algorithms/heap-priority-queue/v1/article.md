
# 🏔️ What is a Heap?

Imagine you’re a **mountain guide** ⛰️, organizing climbers for an expedition. Some climbers are **very experienced**, some are **newbies**, and you need to **quickly pick the strongest or the weakest climber** for certain tasks. You don’t have time to scan the entire group each time, so you line them up cleverly: the **most important climber is always at the front**.

This is exactly what a **heap** does in computer science. A heap is like a **priority line** - a special kind of **binary tree** where either the **smallest or largest element is always at the top**:

- A **Min Heap** makes sure the **smallest element is at the root**.
- A **Max Heap** makes sure the **largest element is at the root**.

Think of it as a magical line: no matter how many climbers join or leave, you always know who’s first.

---

## How the Heap Works

## How the Heap Works: A Deep Dive 🏔️

First of all, let’s use a Min Heap as an example. The Max Heap works the same way, just think of it in reverse.

Imagine you’re in charge of a **line of climbers** waiting to reach the top of a mountain. You want the **smallest (or largest) climber** to always be ready at the front. This is exactly what a heap does, but let’s see **how it actually manages itself**.

### 1. Heap Structure: The Secret Tree Behind the Array

Even though a heap **behaves like a tree**, it’s usually stored in a **simple array**. Each position in the array has a parent and potentially two children:

- If a node is at index `i`:
    - **Left child** → `2 * i + 1`
    - **Right child** → `2 * i + 2`
    - **Parent** → `(i - 1) // 2`

Imagine a Min Heap `[1, 3, 5, 4, 6, 8]`.

```
Array: [1, 3, 5, 4, 6, 8]
Tree:
       1
     /   \
    3     5
   / \   /
  4   6 8
```

- `1` is the **root** (smallest element).
- `3` and `5` are children of `1`.
- `4` and `6` are children of `3`, and `8` is the left child of `5`.

This mapping lets us **jump between array and tree instantly**.

---

### 2. Maintaining Heap Property

The heap property is simple:

- **Min Heap:** Every parent ≤ its children.
- **Max Heap:** Every parent ≥ its children.

But here’s the tricky part: **when you add or remove elements, the heap must “rearrange” itself** to maintain this property.

---

### 3. Inserting a New Element: Bubble Up (Heapify Up)

Let’s say a **new climber with skill 2** arrives. In array terms, we **add it to the end**:

```
Array: [1, 3, 5, 4, 6, 8, 2]
Tree:
       1
     /   \
    3     5
   / \   / \
  4   6 8   **2**
```

Now, the heap property is broken because `2` is smaller than its parent `5`. Time for **bubble up**:

1. Compare with parent: `2 < 5` → swap.
2. New parent index is `2`. Compare with new parent `1`: `2 > 1` → stop.

Final Min Heap:

```
Array: [1, 3, 2, 4, 6, 8, 5]
Tree:

       1
     /   \
    3     **2**
   / \   / \
  4   6 8   5
```

Now the **smallest climber is still at the root**, and the heap property is restored.

---

### 4. Removing the Top Element: Heapify Down

What if the **top climber leaves**? In a Min Heap, we **remove the root**:

1. Take the last element (`5`) and **put it at the root**.
2. Now compare with its children. Swap with the **smaller child** to restore the heap property.

Example:

```
Before removal:
Array: [1, 3, 2, 4, 6, 8, 5]

Remove root (1), move last element (5) to root:
Array: [5, 3, 2, 4, 6, 8]

Heapify down:
- Root 5 vs children 3 and 2 → swap with smaller child 2
Array: [2, 3, 5, 4, 6, 8]

- New index of 5 (index 2), children are 8 (only) → 5 < 8, stop.

```

Resulting Min Heap:

```
Array: [2, 3, 5, 4, 6, 8]
Tree:

       2
     /   \
    3     **5**
   / \   /
  4   6 8
```

The heap always **rebalances itself**, keeping the smallest element at the root (or largest for Max Heap).

---

### 5. Peek Without Removal

Sometimes, you just want to **peek at the top climber** without disturbing the heap. In a Min Heap, this is always `array[0]`. Simple, fast, and efficient.

---

### 6. Complexity

Because each operation only travels **up or down the height of the tree**, all operations are efficient:

- **Insert (bubble up):** `O(log N)`
- **Remove top (heapify down):** `O(log N)`
- **Peek top:** `O(1)`

Remember: a heap is **not sorted**, but it guarantees **quick access to the min or max element**.

---

This is the core of how heaps work. Once you understand **bubble up** and **heapify down**, heaps start to feel like **living structures**: always rebalancing themselves, keeping your priorities at the front.

## Heap Operations in Action

Imagine a heap as a **dynamic leaderboard**:

- When a **new climber arrives**, you **insert** them at the end and let them **bubble up** until the order is correct.
- When the **top climber leaves**, you **replace the root with the last climber** and **heapify down** to restore the order.
- When you just want a **peek**, you look at the root without disturbing the line.

Python makes this simple with `heapq`:

```python
import heapq

# Min Heap
min_heap = []
heapq.heappush(min_heap, 3)
heapq.heappush(min_heap, 1)
heapq.heappush(min_heap, 2)
print("Next climber:", heapq.heappop(min_heap))  # Output: 1

# Max Heap (invert values)
max_heap = []
heapq.heappush(max_heap, -3)
heapq.heappush(max_heap, -1)
heapq.heappush(max_heap, -2)
print("Next strongest climber:", -heapq.heappop(max_heap))  # Output: 3
```

Java uses `PriorityQueue`, and you can reverse it for Max Heap:

```java
import java.util.PriorityQueue;
import java.util.Collections;

public class HeapStory {
    public static void main(String[] args) {
        // Min Heap
        PriorityQueue<Integer> minHeap = new PriorityQueue<>();
        minHeap.add(3);
        minHeap.add(1);
        minHeap.add(2);
        System.out.println("Next climber: " + minHeap.poll()); // Output: 1

        // Max Heap
        PriorityQueue<Integer> maxHeap = new PriorityQueue<>(Collections.reverseOrder());
        maxHeap.add(3);
        maxHeap.add(1);
        maxHeap.add(2);
        System.out.println("Next strongest climber: " + maxHeap.poll()); // Output: 3
    }
}
```

See how simple it is to **always know who’s first**, whether smallest or largest? That’s the beauty of heaps.

## Practice Problems

### 🐉 Easy

1. [2099. Find Subsequence of Length K With the Largest Sum](https://leetcode.com/problems/find-subsequence-of-length-k-with-the-largest-sum)
2. [1046. Last Stone Weight](https://leetcode.com/problems/last-stone-weight)
3. [3507. Minimum Pair Removal to Sort Array I](https://leetcode.com/problems/minimum-pair-removal-to-sort-array-i)
4. [703. Kth Largest Element in a Stream](https://leetcode.com/problems/kth-largest-element-in-a-stream/)
5. [2357. Make Array Zero by Subtracting Equal Amounts](https://leetcode.com/problems/make-array-zero-by-subtracting-equal-amounts)

### 🦧 Medium

1. [253. Meeting Rooms II](https://leetcode.com/problems/meeting-rooms-ii/)
2. [767. Reorganize String](https://leetcode.com/problems/reorganize-string)
3. [1353. Maximum Number of Events That Can Be Attended](https://leetcode.com/problems/maximum-number-of-events-that-can-be-attended/)
4. [692. Top K Frequent Words](https://leetcode.com/problems/top-k-frequent-words)
5. [658. Find K Closest Elements](https://leetcode.com/problems/find-k-closest-elements)
6. [1438. Longest Continuous Subarray With Absolute Diff Less Than or Equal to Limit](https://leetcode.com/problems/longest-continuous-subarray-with-absolute-diff-less-than-or-equal-to-limit)
7. [973. K Closest Points to Origin](https://leetcode.com/problems/k-closest-points-to-origin)
8. [1094. Car Pooling](https://leetcode.com/problems/car-pooling/)

# 🎯 Wrapping Up

Heaps are your **priority compass**. They don’t care about everything - just the next thing that matters most. Master them, and problems that feel like juggling mountains suddenly become as simple as picking the next rock.
