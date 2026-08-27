
# 🌳 What are Tries?

Imagine you’re a **librarian in a magical library** 📚, where books are arranged not just by shelf, but by **every letter in their titles**. You want to **find a book instantly**, **autocomplete suggestions**, or **count how many books start with a certain prefix**. Walking through each shelf one by one would take forever - but there’s a **special tree called a Trie** that makes it lightning-fast.

A **Trie** (pronounced *“try”*) is a **prefix tree**, a type of **multi-way tree** where each node represents a **single character**. Paths from the root to a node spell out a **string**, and **words or keys are stored along these paths**. Tries are especially useful for:

- Autocomplete systems
- Spell checkers
- Word games
- Storing dictionaries efficiently

## Anatomy of a Trie

Let’s visualize a small example. Suppose we want to store the words: `cat`, `car`, `cart`, `dog`.

```
          (root)
          /   \
        c       d
       /         \
      a           o
     / \           \
    t   r           g
         \
          t
```

- Root node → empty (doesn’t hold a letter)
- Each edge → represents a **letter**
- Nodes marked as **end-of-word** → signify a complete word (e.g., `t` in `cat`)

Notice how **shared prefixes are reused**:

- `cat`, `car`, and `cart` all start with `ca`
- `car` and `cart` share `car` before diverging

This makes Tries **memory-efficient** for sets of strings with common prefixes.

---

## Core Operations

### 1. Insertion

To insert a word, start from the root and follow the path for each character:

1. If the character node exists, move to it.
2. If it doesn’t exist, create a new node.
3. After the last character, mark it as **end-of-word**.

Example: insert `cart`:

```
Insert 'c' → exists
Insert 'a' → exists
Insert 'r' → exists
Insert 't' → create new node and mark as end-of-word
```

**Java Example:**

```java
class TrieNode {
    TrieNode[] children = new TrieNode[26];
    boolean isEndOfWord = false;
}

class Trie {
    TrieNode root = new TrieNode();

    void insert(String word) {
        TrieNode node = root;
        for (char ch : word.toCharArray()) {
            int index = ch - 'a';
            if (node.children[index] == null) node.children[index] = new TrieNode();
            node = node.children[index];
        }
        node.isEndOfWord = true;
    }
}
```

---

### 2. Search

To search for a word:

1. Start at root.
2. Follow each character node.
3. If you reach the end of the word and the node is **end-of-word**, the word exists.

```java
boolean search(String word) {
    TrieNode node = root;
    for (char ch : word.toCharArray()) {
        int index = ch - 'a';
        if (node.children[index] == null) return false;
        node = node.children[index];
    }
    return node.isEndOfWord;
}
```

---

### 3. Prefix Search

Tries **shine with prefixes**. To check if any word starts with a given prefix:

1. Traverse nodes for each character.
2. If you can follow the path without hitting `null`, the prefix exists.

```java
boolean startsWith(String prefix) {
    TrieNode node = root;
    for (char ch : prefix.toCharArray()) {
        int index = ch - 'a';
        if (node.children[index] == null) return false;
        node = node.children[index];
    }
    return true;
}

```

---

### 4. Deletion

Deletion is trickier because nodes may be shared between words:

1. Recursively traverse to the end of the word.
2. Unmark `isEndOfWord`.
3. Delete nodes **only if they don’t have other children**.

---

## Complexity

| Operation | Time Complexity | Space Complexity |
| --- | --- | --- |
| Insert | O(L) | O(ALPHABET_SIZE × L × N) |
| Search | O(L) | O(1) |
| StartsWith | O(L) | O(1) |

Where **L = length of the word**, **N = number of words**, and **ALPHABET_SIZE = number of possible characters**.

> Tries can use more memory than hash maps if words are short and sparse, but they guarantee predictable lookup time and efficient prefix queries.
>

---

## Tries in Real Life

- **Autocomplete / search engines**: type “progr” → suggestions: `program`, `progress`
- **Spell checkers**: quickly find valid words starting with a prefix
- **IP routing**: storing prefixes of IP addresses

---

## Practice Problems

### 🐉 Easy

1. [208. Implement Trie (Prefix Tree)](https://leetcode.com/problems/implement-trie-prefix-tree/)
2. [211. Design Add and Search Words Data Structure](https://leetcode.com/problems/design-add-and-search-words-data-structure/)

### 🦧 Medium

1. [720. Longest Word in Dictionary](https://leetcode.com/problems/longest-word-in-dictionary/)
2. [677. Map Sum Pairs](https://leetcode.com/problems/map-sum-pairs/)
3. [820. Short Encoding of Words](https://leetcode.com/problems/short-encoding-of-words/)
4. [1268. Search Suggestions System](https://leetcode.com/problems/search-suggestions-system/)

### 🐲 Hard

1. [472. Concatenated Words](https://leetcode.com/problems/concatenated-words/)

---

# 🎯 Wrapping Up

Tries are **prefix-aware trees**:

- Each node represents a character, paths form words.
- Efficient for **insert, search, and prefix queries**.
- Reuse shared prefixes → save memory for large dictionaries.
- Perfect for autocomplete, spell-checking, word games, and routing.

Once you master Tries, problems that seem string-heavy suddenly become **lightning-fast lookups** in a magical forest of letters.