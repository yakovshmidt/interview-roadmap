
# What are Trees?

Imagine you’re a **forest ranger** 🌲 exploring a forest. The forest is no ordinary forest - it’s magical. Every tree has a **trunk**, **branches**, and **leaves**, and each part holds secrets about how the forest grows. In computer science 💻, this magical forest is called a **Tree**, a hierarchical structure that helps us organize and navigate data efficiently.

A tree starts from a single **root -** the base of the trunk - and spreads into **nodes**, each connected by **edges** like branches connecting parts of the tree. Some nodes are **parents**, some are **children**, and the ones with no further descendants are **leaves**, quietly sitting at the edge of the canopy. Every path from the root to a leaf has a **depth**, and the longest of these paths is called the **height** of the tree.

Let’s look at a small example:

```
       A (root)
     /   \
    B     C
   / \     \
  D   E     F
```

- Root = `A`
- Parent of `B` is `A`, children of `B` are `D` and `E`
- `D`, `E`, and `F` are **leaves**

---

## The Hierarchy

Not all trees are the same in this forest. Some are simple, some are perfectly organized, and others are wild.

- A **binary tree** is disciplined: each node can have at most **two children**, left and right.
- A **full binary tree** is stricter: every node has either **0 or 2 children**, never just one.
- A **perfect binary tree** is flawless: all levels are fully filled, like a perfectly trimmed bonsai.
- A **complete binary tree** is almost perfect: all levels are filled except possibly the last, which fills left to right.
- A **binary search tree (BST)** is wise: for every node, the left child is smaller and the right child is larger. This order gives BSTs a special magic - they can answer questions like “find me this value” very quickly.

Other trees are more flexible. **N-ary trees** let nodes have many children, and **tries** specialize in words and prefixes, letting you navigate through letters like following a secret trail in the forest.

---

## Tree Traversals

Now imagine walking through the forest. You can choose different paths, and these paths represent **traversals** in computer science. How you explore a tree determines the order in which you encounter its nodes.

### Depth-First Search (DFS) - Going Deep 🌊

DFS explores **as deep as possible** before backtracking, like venturing down a narrow branch until you can’t go further, then climbing back and exploring the next branch. There are three DFS paths:

1. **Inorder (Left → Root → Right)**

Imagine standing at `B`. First, you walk all the way left to `D`, then back to `B`, then to `E`. For our tree, the Inorder traversal gives: `D, B, E, A, C, F`.

```jsx
       A (root)
     /   \
    B     C
   / \     \
  D   E     F

  Output: D, B, E, A, C, F
```

Java example:

```java
class Node {
    String val;
    Node left, right;
    Node(String val) { this.val = val; }
}

public class TreeTraversal {

    static void inorder(Node root) {
        if (root == null) return;
        inorder(root.left);
        System.out.print(root.val + " ");
        inorder(root.right);
    }

    public static void main(String[] args) {
        Node root = new Node("A");
        root.left = new Node("B");
        root.right = new Node("C");
        root.left.left = new Node("D");
        root.left.right = new Node("E");
        root.right.right = new Node("F");

        System.out.print("Inorder: ");
        inorder(root);  // Output: D B E A C F
    }
}

```

1. **Preorder (Root → Left → Right)**

Here, you start at the current node, then explore left, then right. Think of it as **announcing each node before exploring its branches**. The Preorder traversal of our tree: `A, B, D, E, C, F`.

```jsx
       A (root)
     /   \
    B     C
   / \     \
  D   E     F

  Output: A, B, D, E, C, F
```

Java example:

```java
static void preorder(Node root) {
    if (root == null) return;
    System.out.print(root.val + " ");
    preorder(root.left);
    preorder(root.right);
}
```

1. **Postorder (Left → Right → Root)**

You explore all branches first, visiting the current node last. Like **cleaning up the leaves before stepping back to the branch above**. Postorder traversal: `D, E, B, F, C, A`.

```jsx
       A (root)
     /   \
    B     C
   / \     \
  D   E     F

  Output: D, E, B, F, C, A
```

Java example:

```java
static void postorder(Node root) {
    if (root == null) return;
    postorder(root.left);
    postorder(root.right);
    System.out.print(root.val + " ");
}
```

---

### Breadth-First Search (BFS) - Level by Level 🚍

Instead of diving deep, you can explore **level by level**, moving across the forest floor first, then climbing higher. BFS is implemented using a **queue**, and it’s useful when you want the **closest nodes first**.

Example traversal of our tree: `A, B, C, D, E, F`.

```jsx
       A (root)
     /   \
    B     C
   / \     \
  D   E     F

  Output: A, B, C, D, E, F
```

Java example:

```java
import java.util.Queue;
import java.util.LinkedList;

static void bfs(Node root) {
    if (root == null) return;
    Queue<Node> q = new LinkedList<>();
    q.add(root);
    while (!q.isEmpty()) {
        Node node = q.poll();
        System.out.print(node.val + " ");
        if (node.left != null) q.add(node.left);
        if (node.right != null) q.add(node.right);
    }
}

public static void main(String[] args) {
    Node root = new Node("A");
    root.left = new Node("B");
    root.right = new Node("C");
    root.left.left = new Node("D");
    root.left.right = new Node("E");
    root.right.right = new Node("F");

    System.out.print("BFS: ");
    bfs(root);  // Output: A B C D E F
}
```

### DFS vs BFS: Choosing Your Path

- **DFS**: Goes deep first (stack or recursion). Efficient for trees that aren’t too wide. Best when you want **all paths** explored.
- **BFS**: Goes level by level (queue). Best for finding the **shortest path** or nearest node.

---

## Complexity and Efficiency 🌐

For a tree with **N nodes**:

- DFS (any order) → `O(N)` because every node is visited once.
- BFS → `O(N)` for the same reason.
- Space: DFS uses recursion stack → `O(h)` where `h` is tree height, BFS uses queue → up to `O(N)` in worst case.

Trees organize **hierarchies and relationships**, making insertions, deletions, and searches efficient, especially for BSTs.

---

## Practice Problems

### 🐉 Easy

1. [270. Closest Binary Search Tree Value](https://leetcode.com/problems/closest-binary-search-tree-value)
2. [543. Diameter of Binary Tree](https://leetcode.com/problems/diameter-of-binary-tree)
3. [938. Range Sum of BST](https://leetcode.com/problems/range-sum-of-bst)
4. [101. Symmetric Tree](https://leetcode.com/problems/symmetric-tree)
5. [100. Same Tree](https://leetcode.com/problems/same-tree)

### 🦧 Medium

1. [314. Binary Tree Vertical Order Traversal](https://leetcode.com/problems/binary-tree-vertical-order-traversal/)
2. [236. Lowest Common Ancestor of a Binary Tree](https://leetcode.com/problems/lowest-common-ancestor-of-a-binary-tree)
3. [199. Binary Tree Right Side View](https://leetcode.com/problems/binary-tree-right-side-view)
4. [1993. Operations on Tree](https://leetcode.com/problems/operations-on-tree)
5. [129. Sum Root to Leaf Numbers](https://leetcode.com/problems/sum-root-to-leaf-numbers)
6. [863. All Nodes Distance K in Binary Tree](https://leetcode.com/problems/all-nodes-distance-k-in-binary-tree)
7. [427. Construct Quad Tree](https://leetcode.com/problems/construct-quad-tree)
8. [1123. Lowest Common Ancestor of Deepest Leaves](https://leetcode.com/problems/lowest-common-ancestor-of-deepest-leaves)

---

# 🎯 Wrapping Up

Trees are hierarchical data structures that organize data efficiently.

- **DFS (Inorder, Preorder, Postorder)** explores nodes deeply, with each traversal serving a specific purpose:
    - **Inorder** → sorted output for BSTs
    - **Preorder** → useful for copying trees
    - **Postorder** → useful for deleting or evaluating trees
- **BFS (Level Order)** explores nodes level by level, useful for shortest paths or nearest nodes.
- **Binary Search Trees (BSTs)** maintain order, allowing efficient search, insert, and delete operations.
- **Complexity:**
    - DFS/BFS → O(N) time
    - DFS recursion → O(h) space, BFS queue → up to O(N) space

Mastering trees means you can traverse, search, and manipulate hierarchical data efficiently—essential skills for coding interviews.