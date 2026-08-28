
# 🗺️ What is a Map?

Imagine you’re at a library. Instead of remembering where every single book is by its position on the shelf (like arrays), you look it up in a **catalog**: you search by the book’s title (the key), and the catalog tells you exactly where the book is (the value).

That’s exactly what a **Map** (also known as a **Dictionary**, **Hash Map**, or **Associative Array**) does in computer science: it stores **key-value pairs**.

- **Key** → a unique identifier (like a book title).
- **Value** → the associated data (like the shelf location).

Unlike arrays or lists, where you access elements by **index**, maps let you access data directly by its **key**, often in constant time.

---

## Maps in Real Life

- You already use maps all the time without realizing it. Think of a **phone book**: a person’s name is the key, and the phone number is the value. Or imagine counting how many times a word appears in a book: the word is the key, and the count is the value.
- **Caches** use maps too - your web browser remembers the response to a page request so it doesn’t have to fetch it again. Databases rely on them for indexing: an ID leads directly to the stored record. Even compilers use maps to track variable names and their assigned values or types.
- They’re everywhere. Counting word frequencies. Storing cache results. Keeping track of variable names in compilers. Representing graphs as adjacency lists. Anytime you need a quick way to associate “thing A” with “thing B,” a map is usually the answer.

---

## How Are Maps Implemented?

There are different ways to implement a map, each with its strengths.

### Hash Map

Most programming languages use some form of **hash map** as their default. The trick here is the **hash function**. When you insert a key, the map doesn’t just drop it into an array. Instead, it runs the key through a hash function, turning it into a number, which then points to a slot in an array.

For example:

- `"Alice"` → `hash("Alice")` → `42` → store at index 42

This clever trick gives us average `O(1)` lookups. But what if two keys land on the same slot?

For instance:

- `"Alice"` → index `42`
- `"Bob"` → index `42`

 That’s a **collision**.

Collisions are inevitable, so maps need strategies to resolve them. One option is **chaining**, where each slot holds a small linked list of key–value pairs. Another is **open addressing**, where the algorithm looks for the next available slot if the original one is taken.

With a good hash function and enough space, collisions stay rare. But if they pile up, performance can degrade to `O(N)`.

Imagine, for instance, that every key you insert ends up with the same hash index, say `42`. All elements would be squeezed into a single bucket 🪣, effectively turning the map into nothing more than a long linked list.

To fix this, some implementations get smarter. For example, since Java 8, long chains inside a bucket are automatically turned into balanced trees, so the worst case becomes `O(log N)` instead of `O(N)`.

### Tree Map

Another approach is to use a balanced binary search tree (like a red–black tree). Here, keys are always stored in sorted order. Operations take O(log N), which is slower than a hash map on average, but you gain the ability to do ordered queries - like “give me the smallest key greater than X.”

### Linked Hash Map

Sometimes you care about order. A **linked hash map** is just like a regular hash map, but it remembers the order in which entries were inserted.

### Concurrent Maps

And of course, in multi-threaded applications, you need thread-safe variants so multiple workers can use the map at the same time without corrupting it.

---

## Operations

- **Insert (Put/Set)** → Add a new key-value pair.
- **Get (Lookup)** → Retrieve the value for a given key.
- **Update** → Modify the value for an existing key.
- **Delete (Remove)** → Remove a key and its value.
- **ContainsKey** → Check if a key exists.
- **Keys/Values/Entries** → Iterate over stored items.

---

## Time Complexity

| Operation | Hash Map (avg) | Hash Map (worst) | Tree Map |
| --- | --- | --- | --- |
| Insert | `O(1)` | `O(N)` | `O(log N)` |
| Get | `O(1)` | `O(N)` | `O(log N)` |
| Delete | `O(1)` | `O(N)` | `O(log N)` |
| Iterate | `O(N)` | `O(N)` | `O(N)` |

> The worst case for a Hash Map happens when many keys collide into the same bucket, reducing performance to O(N). Some implementations (like Java’s `HashMap` since Java 8) optimize this by converting long collision chains (linked lists) into balanced trees, improving worst-case operations to O(log N).
>

---

## Maps in Code

In Python, maps are called `dict` and come built-in:

```python
phone_book = {}
phone_book["Alice"] = "123-456"
phone_book["Bob"] = "789-012"

print(phone_book["Alice"])   # Lookup
phone_book["Alice"] = "999-999"  # Update
del phone_book["Bob"]          # Delete
print("Alice" in phone_book)   # Existence chec
```

In Java, you’d use a `HashMap`:

```java
import java.util.HashMap;

public class PhoneBookExample {
    public static void main(String[] args) {
        HashMap<String, String> phoneBook = new HashMap<>();
        phoneBook.put("Alice", "123-456");
        phoneBook.put("Bob", "789-012");

        System.out.println(phoneBook.get("Alice")); // Lookup
        phoneBook.put("Alice", "999-999"); // Update
        phoneBook.remove("Bob");           // Delete
        System.out.println(phoneBook.containsKey("Alice")); // Check existence
    }
}
```

---

# 🎯 Practice Problems

### 🎾 Easy

1. [1. Two Sum](https://leetcode.com/problems/two-sum/description/)
2. [242. Valid Anagram](https://leetcode.com/problems/valid-anagram/description/)
3. [217. Contains Duplicate](https://leetcode.com/problems/contains-duplicate/description/)
4. [387. First Unique Character in a String](https://leetcode.com/problems/first-unique-character-in-a-string/description/)
5. [202. Happy Number](https://leetcode.com/problems/happy-number/description/)

### 🏀 Medium

1. [3. Longest Substring Without Repeating Characters](https://leetcode.com/problems/longest-substring-without-repeating-characters/description/)
2. [49. Group Anagrams](https://leetcode.com/problems/group-anagrams/description/)
3. [560. Subarray Sum Equals K](https://leetcode.com/problems/subarray-sum-equals-k/description/)
4. [128. Longest Consecutive Sequence](https://leetcode.com/problems/longest-consecutive-sequence/description/)
5. [981. Time Based Key-Value Store](https://leetcode.com/problems/time-based-key-value-store/description/)
6. [138. Copy List with Random Pointer](https://leetcode.com/problems/copy-list-with-random-pointer/)
7. [146. LRU Cache](https://leetcode.com/problems/lru-cache/description/)

### 🧶 Hard

❗Please solve hard questions **only if your time allows** - they are optional.

1. [460. LFU Cache](https://leetcode.com/problems/lfu-cache/description/)

---

## 🔁 Revisit Earlier Problems With Maps

❗Please revisit earlier problems **only if your time allows** - they are optional.

These you’ve probably seen with array & list / stack & queue problems - now the goal is to consciously reach for **maps**:

1. [347. Top K Frequent Elements](https://leetcode.com/problems/top-k-frequent-elements/description/) → Solve it using a map as it is explained [here](https://leetcode.com/problems/top-k-frequent-elements/solutions/7136421/easy-code-in-java/).
2. [20. Valid Parentheses](https://leetcode.com/problems/valid-parentheses/) → Instead of many ifs, store bracket pairs in a map.
3. [496. Next Greater Element I](https://leetcode.com/problems/next-greater-element-i/) → Precompute map of “next greater” using stack.
4. [739. Daily Temperatures](https://leetcode.com/problems/daily-temperatures/description/) → Could be solved with map from value → index.

---

# 🦍 Wrapping Up

Maps are one of the **most powerful and widely used data structures**.

- **Hash Maps** → lightning-fast lookups and inserts in average `O(1)`.
- **Tree Maps** → sorted keys with `O(log N)` performance.
- **Sets** → special case of maps with only keys.
- **Variants** like ordered maps, multimaps, and bi-maps extend functionality.

Mastering maps will supercharge your problem-solving skills since they appear in **almost every coding interview**. 🚀
