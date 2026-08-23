## Arrays

Arrays are the backbone of many coding interview problems. They store elements in
contiguous memory and provide constant-time access when an index is known.

```python
fruits = ["apple", "banana", "cherry", "date"]
print(fruits[1])  # banana
```

Dynamic arrays, such as Java's `ArrayList`, grow when their capacity is exhausted.
Appending is usually **O(1) amortized**, while inserting or deleting in the middle is
**O(N)** because elements must shift.

## Linked lists

A linked list stores values in nodes. Each node points to the next node, so reaching an
item by position requires sequential traversal.

```python
class Node:
    def __init__(self, value):
        self.value = value
        self.next = None
```

Insertion or deletion is **O(1)** only when the relevant node or predecessor is already
known. Finding that position still takes **O(N)**.

## Arrays vs. lists

| Operation          | Array | Linked list |
| ------------------ | ----- | ----------- |
| Access by index    | O(1)  | O(N)        |
| Search by value    | O(N)  | O(N)        |
| Insert at the head | O(N)  | O(1)        |
| Memory overhead    | Low   | High        |
