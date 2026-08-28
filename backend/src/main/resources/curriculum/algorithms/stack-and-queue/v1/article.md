
Stacks and queues are fundamental building blocks of data structures and algorithms. They may look simple compared to arrays or trees, but they appear in countless interview questions. From parsing expressions and managing recursion to scheduling tasks and traversing graphs - stacks and queues quietly power many algorithms behind the scenes.

A good understanding of how they work, their trade-offs, and their real-world applications can help you solve problems much faster in coding interviews.

# 🥞 What is a Stack?

Think about a **stack of plates** in a cafeteria. You can only put a new plate on top, and you can only take the top plate off. The last plate you placed is the first one you’ll remove.

That’s exactly what a **Stack** is in computer science: a linear data structure that follows the **Last In, First Out (LIFO)** principle.

## Examples

- Stack of books, plates, or boxes.
- Undo/Redo feature in text editors.
- Browser history (go back to the last page you visited).
- Function calls (your program maintains a “call stack”).

## Operations

- **Push** → add an element to the top.
- **Pop** → remove the top element.
- **Peek (Top)** → check the top element without removing it.
- **IsEmpty** → check if the stack is empty.

## Implementing a Stack

Stacks can be implemented in a couple of ways:

- **Array-based**: Use an array and a pointer to the top element. Easy to implement, fast access.
- **Linked list-based**: Use nodes where each node points to the next, with the top of the stack as the head of the list. Flexible size, no need to predefine capacity.

## Time Complexity

All operations are **`O(1)`**, since we only ever touch the top.

## Implementation

Stacks can be built with arrays (fixed or dynamic) or linked lists. In practice, Python’s list and Java’s `Stack` / `Deque` are commonly used.

```python
stack = []
stack.append(1)   # Push
stack.append(2)
print(stack[-1])  # Peek → 2
stack.pop()       # Pop → removes 2
```

# 🚶🚶 What is a Queue?

Now imagine waiting in a line for a concert ticket. The first person in line gets served first, and newcomers always join the end of the line.

This is a **Queue**: a linear data structure that follows **First In, First Out (FIFO)**.

## Examples

- People waiting in line for a bus.
- Print job scheduling.
- Customer service requests.
- **Breadth-First Search (BFS)** in graphs.
- Handling tasks in asynchronous systems (e.g., message queues).

## Operations

- **Enqueue** → add an element to the end.
- **Dequeue** → remove the element at the front.
- **Front** → check the first element without removing it.
- **Rear** → check the last element.
- **IsEmpty** → check if the queue is empty.

## Time Complexity

All operations are **`O(1)`**.

## Implementation

In Python, `collections.deque` is the go-to for queues. Using lists is inefficient for dequeueing, since removing from the front is O(N).

```python
from collections import deque

q = deque()
q.append(1)    # Enqueue
q.append(2)
print(q[0])    # Front → 1
q.popleft()    # Dequeue → removes 1
```

# 🔄 Deque (Double-Ended Queue)

A **Deque** (pronounced *deck*) is like a queue, but with a twist: you can **insert and remove elements from both the front and the back**. Think of it as a super-flexible line at a bakery: you can join at the back like a normal queue, or sometimes the bakery lets VIPs jump in at the front. Likewise, when serving people, you can remove from either end depending on the rules.

## Real-world and software use cases

- Palindrome checking (compare both ends).
- Sliding window problems (find min/max in a moving range).
- Designing caches (LRU Cache often uses a deque).

In Python, `deque` from `collections` already supports this:

```python
dq = deque()
dq.append(1)       # Add rear
dq.appendleft(2)   # Add front
print(dq)          # deque([2, 1])
dq.pop()           # Remove rear
dq.popleft()       # Remove front
```

## Operations

- Insert/remove at **front** → O(1).
- Insert/remove at **rear** → O(1).

## Time Complexity

All operations are **`O(1)`**.

# ⚖️ Comparing Stack / Queue / Deque

| Feature | Stack | Queue | Deque |
| --- | --- | --- | --- |
| Order | LIFO | FIFO | Both ends |
| Insert | Top | Rear | Front + Rear |
| Remove | Top | Front | Front + Rear |
| Use Cases | Undo, recursion, expression parsing | BFS, scheduling, async tasks | Sliding windows, palindrome check, caches |

# ⚡ Variations of Stacks / Queues

## Min/Max Stack

A **Min/Max Stack** is a special type of stack that not only supports the usual stack operations (**push**, **pop**, **peek**) but also allows you to **retrieve the minimum/maximum element in constant time, O(1)**.

Let’s discuss the Min Stack, although everything we discuss can also be applied to the Max Stack. Imagine a stack of plates where each plate has a number written on it. Normally, to find the smallest number, you’d have to remove all plates one by one and check each number. With a Min Stack, you can always know the smallest number **without removing any plates**.

### How It Works

The key idea is to maintain an **auxiliary stack** alongside the main stack:

1. **Main stack** – stores all the elements you push.
2. **Min stack** – keeps track of the current minimum elements.

Whenever you **push** a new element:

- Compare it with the current minimum (top of the min stack).
- If it’s smaller or equal, push it onto the min stack as well.

Whenever you **pop** an element:

- If the popped element is equal to the top of the min stack, pop it from the min stack too.

This way, the top of the min stack **always holds the minimum element** of the main stack.

Don’t hesitate to implement the Min Stack on [LeetCode](https://leetcode.com/problems/min-stack) 😉.

### Time Complexity

For all operations, including retrieving the minimum element, the time complexity is `O(1)`.

## Monotonic Stack

A **Monotonic Stack** is a special type of stack where the elements are always maintained in a **specific order -** either strictly increasing or strictly decreasing. This structure allows you to efficiently solve problems that require information about **next greater/smaller elements** or **ranges** without repeatedly scanning the array.

Think of it as organizing a stack of books by height: every new book you place either keeps the stack in ascending height or descending height. When a new book breaks the order, you remove books from the top until the order is restored.

### **How It Works**

1. Choose the order: **increasing** or **decreasing**.
2. Iterate through the array:
    - While the current element **breaks the monotonic order** of the stack (larger for increasing, smaller for decreasing), pop elements from the stack.
    - After popping, push the current element (or its index) onto the stack.
3. Use the popped elements to calculate results like next greater/smaller values.

The key insight is that **each element is pushed and popped at most once**, which is why the overall time complexity is **O(N)**.

### Types of Monotonic Stack

- **Increasing Monotonic Stack** 🔺
    - Elements increase from bottom to top.
    - Useful to find the **next smaller element**.
- **Decreasing Monotonic Stack** 🔻
    - Elements decrease from bottom to top.
    - Useful to find the **next greater element**.

### Time Complexity

- **Push/Pop per element** → Each element is pushed **once** and popped **once**.
- Overall complexity → **O(N)**.
- No element is processed more than twice, even though there is a `while` loop inside a loop.

There are plenty of problems on LeetCode related to the [Monotonic Stack](https://leetcode.com/problem-list/monotonic-stack/). Whenever you are free, don’t hesitate to explore them as well 😉

## Monotonic Queue

A **Monotonic Queue** is a specialized queue where the elements are maintained in a **specific order** - either **strictly increasing** or **strictly decreasing**.

Think of it as a line at a theme park where the heights of people are arranged in ascending or descending order as they enter. When a new person arrives, you may need to rearrange the line (remove some people) to keep the order intact.

This ordering allows us to efficiently track **minimum or maximum values** over a **sliding window** without rescanning all elements.

### How It Works

1. Choose the order: **increasing** (for minimum) or **decreasing** (for maximum).
2. Iterate through the array and for each element:
    - Remove elements from the **back of the queue** that break the monotonic order.
    - Add the current element (or its index) to the back of the queue.
    - Remove elements from the **front of the queue** if they fall outside the current sliding window.
3. The **front of the queue** always contains the current minimum (for increasing queue) or maximum (for decreasing queue) in the window.

### Time Complexity

- **Push/Pop per element** → Each element is added **once** and removed **once**.
- Overall complexity → **O(N)** for an array of length `N`.
- The `while` loop inside the iteration does not increase complexity because every element is processed at most twice.

# 🎯 Practice Problems

### 🎾 Easy

1. [20. Valid Parentheses](https://leetcode.com/problems/valid-parentheses/)
2. [225. Implement Stack using Queues](https://leetcode.com/problems/implement-stack-using-queues/)
3. [232. Implement Queue using Stacks](https://leetcode.com/problems/implement-queue-using-stacks/description/)
4. [346. Moving Average from Data Stream](https://leetcode.com/problems/moving-average-from-data-stream/description/)
5. [1047. Remove All Adjacent Duplicates In String](https://leetcode.com/problems/remove-all-adjacent-duplicates-in-string/description/)
6. [844. Backspace String Compare](https://leetcode.com/problems/backspace-string-compare/description/)
7. [144. Binary Tree Preorder Traversal](https://leetcode.com/problems/binary-tree-preorder-traversal/description/)
8. [145. Binary Tree Postorder Traversal](https://leetcode.com/problems/binary-tree-postorder-traversal/description/)
9. [589. N-ary Tree Preorder Traversal](https://leetcode.com/problems/n-ary-tree-preorder-traversal/description/)
10. [590. N-ary Tree Postorder Traversal](https://leetcode.com/problems/n-ary-tree-postorder-traversal/description/)

### 🏀 Medium

1. [155. Min Stack](https://leetcode.com/problems/min-stack/description/)
2. [739. Daily Temperatures](https://leetcode.com/problems/daily-temperatures/)
3. [496. Next Greater Element I](https://leetcode.com/problems/next-greater-element-i/description/)
4. [503. Next Greater Element II](https://leetcode.com/problems/next-greater-element-ii/description/)
5. [150. Evaluate Reverse Polish Notation](https://leetcode.com/problems/evaluate-reverse-polish-notation/)
6. [1381. Design a Stack With Increment Operation](https://leetcode.com/problems/design-a-stack-with-increment-operation/description/)
7. [341. Flatten Nested List Iterator](https://leetcode.com/problems/flatten-nested-list-iterator/description/)
8. [622. Design Circular Queue](https://leetcode.com/problems/design-circular-queue/)
9. [641. Design Circular Deque](https://leetcode.com/problems/design-circular-deque/description/)
10. [114. Flatten Binary Tree to Linked List](https://leetcode.com/problems/flatten-binary-tree-to-linked-list/description/)
11. [944. Validate Stack Sequences](https://leetcode.com/problems/validate-stack-sequences/)
12. [1111. Maximum Nesting Depth of Two Valid Parentheses Strings](https://leetcode.com/problems/maximum-nesting-depth-of-two-valid-parentheses-strings/description/)
13. [1541. Minimum Insertions to Balance a Parentheses String](https://leetcode.com/problems/minimum-insertions-to-balance-a-parentheses-string/)
14. [1441. Build an Array With Stack Operations](https://leetcode.com/problems/build-an-array-with-stack-operations/)
15. [1019. Next Greater Node In Linked List](https://leetcode.com/problems/next-greater-node-in-linked-list/)
16. [856. Score of Parentheses](https://leetcode.com/problems/score-of-parentheses/)
17. [1190. Reverse Substrings Between Each Pair of Parentheses](https://leetcode.com/problems/reverse-substrings-between-each-pair-of-parentheses/)
18. [1670. Design Front Middle Back Queue](https://leetcode.com/problems/design-front-middle-back-queue/)
19. [281. Zigzag Iterator](https://leetcode.com/problems/zigzag-iterator/)

# Wrapping Up

Stacks and queues may look simple, but they appear everywhere in interview problems.

- **Stack** → perfect for *reversals, recursion, backtracking*. Works on **LIFO**, so the last item added is the first removed.
- **Queue** → ideal for *scheduling, BFS, and fair order processing*. Works on **FIFO**, so the first item added is the first removed.
- **Deque** → a flexible powerhouse for *sliding windows and advanced patterns*. Allows insertion/removal from both ends.
- **Min Stack** → a stack that can **return the minimum element in O(1)**. Useful for problems where you need to constantly track the smallest value while still performing standard stack operations.
- **Monotonic Stack** → maintains elements in **strictly increasing or decreasing order**, enabling efficient solutions for *Next Greater/Smaller Element*, *Largest Rectangle in Histogram*, and *Daily Temperatures*. Each element is pushed/popped at most once, giving **O(N)** time complexity.
- **Monotonic Queue** → a queue with elements kept in order (increasing or decreasing), allowing efficient **min/max lookups in sliding windows**. Ideal for *Sliding Window Maximum*, *dynamic programming optimizations*, and other range query problems.

Congrats on completing one more step in your journey! 🚀
