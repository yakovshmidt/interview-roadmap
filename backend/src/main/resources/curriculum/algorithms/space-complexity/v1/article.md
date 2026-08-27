
# What is Space Complexity?

**Space complexity** measures the total amount of memory an algorithm needs to run, relative to the size of its input. While **time complexity** tells you *how fast* an algorithm is, space complexity tells you *how much memory* it consumes. Both are critical when evaluating an algorithm’s efficiency, especially in environments with limited resources.

We usually express space complexity in **Big O notation** (e.g., $O(1)$, $O(N)$, $O(N^2)$), which captures how memory requirements grow as the input grows.

# Time vs. Space - The Trade-off

Many algorithms balance memory use and speed. You can often use more memory to make things faster, or use less memory but run slower.

- **More memory for faster execution**
    - Examples: Remembering results so you don’t calculate them again.
    - E.g., storing answers to simple math problems (like sums of numbers) instead of recalculating each time.
- **Less memory but slower execution**
    - Examples: Processing items one by one without storing them all.
    - E.g., adding numbers from a long list directly instead of keeping all intermediate sums in memory.

💡 **Interview Tip:** Mention whether your solution favors speed or memory and why - this shows you understand trade-offs.

# Fixed vs. Flexible Part

The space used by an algorithm generally comes from two sources:

1. **Fixed Part** - independent of the input size.
    - Examples: constants, fixed-size buffers, and configuration data.

    ```python
    def example_function(arr):
        x = 42              # Fixed
        flag = True         # Fixed
        fixed_array = [0]*100  # Fixed-size array
        return x + arr[0]
    ```

    No matter how big `fixed_variable`, `flag`, and `fixed_array` are, their sizes are fixed and won’t grow regardless of changes to the size of `arr`.

    This is **O(1)** space (if we avoid the input parameter from the calculation).

2. **Flexible Part** - depends on the size or structure of the input.
    - Example:

    ```python
    def variable_part_example(arr):
        temp = [0] * len(arr)  # Grows with input
        return temp
    ```

    If the input doubles in size, so does `temp`.
    This is **O(n)** space.


## Think of Memory Like a Backpack

Let’s deep dive into the differences between Fixed and Flexible parts:

When we talk about **space complexity**, we’re basically asking: *“How much memory does my program need while it’s running?”* It’s a bit like thinking about the size of your backpack 🎒 - how much stuff you have to carry with you at any given moment.

The first thing to know is that some things never grow (Fixed Part). If you have a single variable, a boolean flag, or even a fixed-size array, they take up the same amount of memory no matter how big your input is. A single integer might take 4 bytes, a boolean maybe 1 byte, and an array of 100 integers will always take 400 bytes - even if you run the program for hours. In Big-O notation, we call this **O(1) space** - constant memory.

Things start to change when you have data structures that grow with your input (Flexible Part). For example, if you use a dynamic array or a list that stores every new element you add, the space it uses will grow proportionally to the number of elements. If you push `N` elements into it, you’re looking at **O(N) space**.

It’s also worth remembering that every variable takes some memory, even something as small as a loop counter. But if the number of variables doesn’t depend on your input size, it still counts as constant space.

Then there’s the stack - something people often forget about. Every time you call a function, your program uses a little bit of memory to store parameters, local variables, and return information. In recursion, these function calls pile up until the recursion starts unwinding, so the deeper the recursion, the more stack space you use. For example, a recursion that goes `n` levels deep will need **O(n)** stack space.

And finally, there’s hidden space. Some data structures - like hash maps, graphs, or even strings - need extra memory under the hood. Hash maps store buckets, graphs store adjacency lists, and strings keep not just the characters but also metadata like their length.

The quick mental trick is this: if the thing you’re storing has a size that doesn’t change with the input, it’s constant space. If it grows with your input, it’s proportional space. And if you’re using recursion, don’t forget to account for the stack. Once you start thinking about memory like a backpack, it’s much easier to spot where it’s getting heavier.

# Should I Include or Exclude Input and Output Space?

In coding interviews, space complexity measures how much memory an algorithm uses relative to the size of its input. But there’s a subtle detail that trips people up: **should we count the memory used by the input and output themselves?**

There are **two common approaches**:

1. **Including Input and Output Space**
    - This method measures the **entire** memory footprint - input data, output data, and any extra space used while processing.
    - It’s a “full picture” approach.
2. **Excluding Input and Output Space**
    - This method only counts **auxiliary space** - memory allocated beyond the given input, such as temporary variables, helper data structures, or recursion stack space.
    - It focuses on the *extra* work the algorithm is doing in terms of memory usage.

💡 **Interview Tip:** Different interviewers expect different interpretations, so it’s always a good idea to clarify which convention you’re using before answering.

## **Example**

```python
def sum_array(arr):
    total_sum = 0
    for i in range(len(arr)):
        total_sum += arr[i]
    return total_sum
```

- Including Input Space:
    - Input: `O(n)` for `arr`
    - Extra: `O(1)` for `total_sum` and `i`
    - Total: `O(n)`
- Excluding Input Space:
    - Extra: `O(1)` only
    - Total: `O(1)`

# Wrapping Up

Understanding **space complexity** lets you build algorithms that don’t waste memory, which is especially handy when resources are limited. Considering both **time and space** helps you pick the smartest approach, keeping things fast without using more memory than necessary.
