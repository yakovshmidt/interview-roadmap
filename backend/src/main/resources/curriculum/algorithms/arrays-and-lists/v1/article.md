## Arrays

Arrays and lists are the backbone of many coding interview problems. Whether you are
searching, sorting, working through dynamic programming, or traversing a graph, you will
almost always touch them in some form. A solid understanding of their properties,
time-and-space trade-offs, and operations gives you a strong interview foundation.

### What is an array?

An **array** is a collection of elements stored in **contiguous memory**. Each element is
identified by an **index**, so access is extremely fast:

- `arr[0]` is the first element.
- `arr[n - 1]` is the last element.

Think of an array as a row of lockers. Each locker has an address—its index—and stores
one item. If you know the locker number, you can open it immediately.

```python
fruits = ["apple", "banana", "cherry", "date"]
print(fruits[1])  # banana
```

### Array properties

- **Index-based access:** retrieving an element by index takes **O(1)** time, regardless
  of the array's length.
- **Fixed size for language-level arrays:** Java, C, and C++ arrays have a capacity chosen
  when they are created. Resizing requires a new array and copying elements.
- **Contiguous memory:** adjacent storage improves cache locality, making sequential
  traversal efficient.
- **Homogeneous elements:** strongly typed languages normally store values of one type,
  giving each element a predictable size and memory layout.

### Fixed-size arrays

- **Capacity is set when declared.** The system can allocate one contiguous block, but
  growing it later requires a replacement array.
- **Access by index is fast.** Looking up or updating a known position takes **O(1)**.
- **Insertion and deletion can be costly.** Adding or removing an item near the beginning
  or middle requires shifting later elements, which takes **O(N)**.

#### Time complexity

- Access by index → **O(1)**
- Search by value → **O(N)**
- Insert at the end → **O(1)** when unused capacity exists
- Insert at the beginning or middle → **O(N)**
- Delete at the end → **O(1)**
- Delete at the beginning or middle → **O(N)**

### Dynamic arrays

Python's `list`, Java's `ArrayList`, and C++'s `vector` are dynamic-array structures.
They provide array-style access while growing their backing storage when needed.

- **Start small and grow as needed.** This is useful when the final element count is not
  known in advance.
- **Resize occasionally.** When capacity is exhausted, the implementation allocates a
  larger array and copies the existing elements. That resize costs **O(N)**, but it does
  not happen on every append.
- **Append efficiently.** Appending is usually **O(1) amortized**. Inserting or deleting
  near the beginning or middle still requires **O(N)** shifts.

#### Time complexity

- Access by index → **O(1)**
- Append → **O(1) amortized**
- Insert at an arbitrary index → **O(N)**
- Delete at an arbitrary index → **O(N)**
- Search by value → **O(N)**

Additional details:

- **Memory overhead:** extra unused capacity reduces how often the array must resize.
- **Cache friendliness:** contiguous storage supports efficient iteration.
- **Common use case:** choose a dynamic array when you need random access and frequent
  additions at the end, but few insertions or deletions in the middle.

```python
arr = []
arr.append(1)       # O(1) amortized
arr.append(2)
arr.insert(1, 10)   # O(N), because elements shift
```

### Multidimensional arrays

A 2D array is like a grid or spreadsheet. Access remains **O(1)** when the row and column
are known.

```python
matrix = [
    [1, 2, 3],
    [4, 5, 6],
    [7, 8, 9],
]

print(matrix[1][2])  # 6
```

> **Interview tip:** many array problems reduce to traversing a 2D matrix—for example,
> flood fill, spiral order, rotate image, and Sudoku.

#### Time complexity

- Access by row and column → **O(1)**
- Traverse every element in a 2D array → **O(M × N)**

## What is a list?

In data-structure terminology, a **list** often means a **linked list**. Unlike an array,
its elements are not stored contiguously. Each node contains a value and a reference to
the next node.

Imagine a treasure map: every clue tells you where to find the next one.

```python
class Node:
    def __init__(self, value):
        self.value = value
        self.next = None


head = Node(1)
head.next = Node(2)
head.next.next = Node(3)
```

### List properties

- **Dynamic size:** linked lists can grow without reallocating one contiguous block.
- **Insertion and deletion:** changing links is efficient when the relevant node or its
  predecessor is already known. Adding or removing at the head takes **O(1)**. Adding at
  the tail is **O(1)** with a maintained tail pointer; otherwise reaching the tail takes
  **O(N)**.
- **Sequential access:** reaching a particular index requires traversal and takes
  **O(N)**.
- **Memory overhead:** every node stores at least one extra reference.
- **Common variants:** singly linked, doubly linked, and circular linked lists.

### Time complexity

- Access by index → **O(N)**
- Search by value → **O(N)**
- Insert at the head → **O(1)**
- Insert at the tail with a tail pointer → **O(1)**
- Delete at the head → **O(1)**
- Delete by value or index → **O(N)**, because the position must be found first

## Arrays vs. lists

| Operation            | Fixed or dynamic array | Singly linked list                                 |
| -------------------- | ---------------------- | -------------------------------------------------- |
| Access by index      | O(1)                   | O(N)                                               |
| Search by value      | O(N)                   | O(N)                                               |
| Insert at the end    | O(1) or amortized O(1) | O(1) with a tail pointer                           |
| Insert in the middle | O(N)                   | O(1) when the predecessor is known; otherwise O(N) |
| Delete at the end    | O(1)                   | O(N)                                               |
| Delete in the middle | O(N)                   | O(1) when the predecessor is known; otherwise O(N) |
| Delete at the head   | O(N)                   | O(1)                                               |
| Memory overhead      | Low                    | High                                               |

The important linked-list distinction is whether you already have the relevant node or
predecessor. Changing links can be **O(1)**; finding that position by index or value is
still **O(N)**.

## Common interview traps

1. **Choosing between an array and a linked list**
   - Choose an array when random access, compact storage, or cache-friendly traversal is
     important.
   - Choose a linked list when you already have the relevant node and need frequent link
     changes without shifting surrounding elements.
2. **Forgetting dynamic-array resizing**
   - Most appends take **O(1)**, while occasional resizing takes **O(N)**.
   - That is why append is described as **O(1) amortized**. Revisit the Time Complexity and
     Big O Notation material from the roadmap if this distinction is unfamiliar.
3. **Ignoring recursive stack space**
   - Recursive linked-list solutions consume call-stack space and can overflow on deep
     inputs. An iterative solution is often safer in production.
4. **Misreading multidimensional complexity**
   - Known-coordinate access is **O(1)**, but traversing a 2D array is **O(M × N)** and a
     3D array is **O(M × N × P)**.
