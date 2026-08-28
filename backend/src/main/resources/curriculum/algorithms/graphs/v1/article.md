
# What are Graphs?

Imagine you are an **explorer in a vast city** 🗺️, where every building is a place, and streets, bridges, and tunnels connect them. Your job is to **find paths, explore neighborhoods, and plan efficient routes**. This city is a **graph**: a network of **nodes (places)** and **edges (connections)**.

Some streets are **one-way**; others are two-way. Some paths are longer or more costly (**weighted edges**), while others are all equal. Understanding this map is key to solving many coding interview problems, from finding the **shortest path** to detecting **cycles** or organizing tasks in order.

## Graph Representation

Before exploring, you need a way to **store this city in your program**. Two common methods exist:

### Adjacency List

Think of each building in your city **keeping a personal list of its neighbors**. This is the **adjacency list**.

- **Pros:**
    - Memory-efficient for **sparse graphs** (few connections).
    - Easy to iterate through neighbors.
- **Cons:**
    - Checking if an edge exists between two nodes can be slower (you may need to scan the list).

**Java Example:**

```java
class Graph {
    int V;
    List<List<Integer>> adjList;

    Graph(int V) {
        this.V = V;
        adjList = new ArrayList<>();
        for (int i = 0; i < V; i++) adjList.add(new ArrayList<>());
    }

    void addEdge(int u, int v) {
        adjList.get(u).add(v);
        adjList.get(v).add(u); // undirected graph
    }
}
```

**Visual:**

```
0 → 1, 2
1 → 0, 3
2 → 0
3 → 1
```

### Adjacency Matrix

Now imagine your city is a **grid map**, where each row and column represents a building, and a cell `matrix[u][v]` shows whether a road exists (or its weight). This is the **adjacency matrix**.

- **Pros:**
    - Checking if an edge exists between any two nodes is **instant**.
    - Conceptually simple for dense graphs.
- **Cons:**
    - Uses `O(V²)` memory, even if the graph has very few edges.

Java Example:

```java
class GraphMatrix {
    int V;
    int[][] matrix;

    GraphMatrix(int V) {
        this.V = V;
        matrix = new int[V][V];
    }

    void addEdge(int u, int v, int weight) {
        matrix[u][v] = weight;
        matrix[v][u] = weight; // undirected graph
    }

```

Visual:

```
    0 1 2 3
0 [ 0 1 1 0 ]
1 [ 1 0 0 1 ]
2 [ 1 0 0 0 ]
3 [ 0 1 0 0 ]
```

✅ **Rule of Thumb:**

- Sparse graph (few edges): Use Adjacency List.
- Dense graph (many edges): Use Adjacency Matrix.

## Traversals

Traversal is about **visiting places systematically**. You can either **spread out level by level** or **dive deep into paths**.

### BFS - Spreading Out

Imagine dropping a pebble in a pond. Waves spread outward, reaching neighboring places first, then the next layer, and so on. That’s **Breadth-First Search (BFS)**.

- **Use BFS** for:
    - Shortest path in **unweighted graphs**
    - Checking connectivity
    - Level-order exploration

Java example:

```java
void bfs(int start, List<List<Integer>> adjList) {
    boolean[] visited = new boolean[adjList.size()];
    Queue<Integer> queue = new LinkedList<>();
    queue.add(start);
    visited[start] = true;

    while (!queue.isEmpty()) {
        int node = queue.poll();
        System.out.print(node + " ");
        for (int neighbor : adjList.get(node)) {
            if (!visited[neighbor]) {
                visited[neighbor] = true;
                queue.add(neighbor);
            }
        }
    }
}
```

### DFS - Diving deep

Sometimes, you **follow a path as far as possible**, then backtrack when you reach a dead end. This is **Depth-First Search (DFS)**, perfect for exploring mazes or finding hidden paths.

- **Use DFS** for:
    - Cycle detection
    - Connected components
    - Topological sorting

```java
void dfs(int node, boolean[] visited, List<List<Integer>> adjList) {
    visited[node] = true;
    System.out.print(node + " ");
    for (int neighbor : adjList.get(node)) {
        if (!visited[neighbor]) dfs(neighbor, visited, adjList);
    }
}
```

## Shortest Path Algorithms

Imagine delivering supplies efficiently across your city. You want the **shortest path** from your starting point to every destination.

### Dijkstra’s Algorithm

If roads have travel times (**non-negative**), Dijkstra finds the quickest route from your start point to every other place. It uses a **priority queue**, always choosing the next closest unexplored location.

```java
void dijkstra(int src, List<List<int[]>> adj) {
    int V = adj.size();
    int[] dist = new int[V];
    Arrays.fill(dist, Integer.MAX_VALUE);
    dist[src] = 0;

    PriorityQueue<int[]> pq = new PriorityQueue<>(Comparator.comparingInt(a -> a[1]));
    pq.add(new int[]{src, 0});

    while (!pq.isEmpty()) {
        int[] current = pq.poll();
        int u = current[0], d = current[1];
        if (d > dist[u]) continue;

        for (int[] edge : adj.get(u)) {
            int v = edge[0], w = edge[1];
            if (dist[u] + w < dist[v]) {
                dist[v] = dist[u] + w;
                pq.add(new int[]{v, dist[v]});
            }
        }
    }

    System.out.println(Arrays.toString(dist));
}
```

### Special Cases

- Negative weights? Use **Bellman-Ford**, which also detects negative cycles.
- Want **shortest paths between all nodes**? **Floyd-Warshall** handles that.

## Topological Sort

Now imagine some tasks must be done in order: build foundations before walls, walls before the roof. This is a **Directed Acyclic Graph (DAG)**. **Topological sort** gives a valid order of execution.

```java
void topologicalSort(int V, List<List<Integer>> adj) {
    boolean[] visited = new boolean[V];
    Stack<Integer> stack = new Stack<>();
    for (int i = 0; i < V; i++)
        if (!visited[i]) dfsTopo(i, visited, stack, adj);
    while (!stack.isEmpty()) System.out.print(stack.pop() + " ");
}

void dfsTopo(int node, boolean[] visited, Stack<Integer> stack, List<List<Integer>> adj) {
    visited[node] = true;
    for (int neighbor : adj.get(node)) if (!visited[neighbor]) dfsTopo(neighbor, visited, stack, adj);
    stack.push(node);
}
```

## Detecting Cycles and Connected Components

Sometimes streets loop back on themselves or areas are isolated. You need to **detect cycles** and **find connected components**.

- **Cycle detection:**
    - Directed graphs: use **DFS with recursion stack**
    - Undirected graphs: use **Union-Find / Disjoint Set**
- **Connected components:** use DFS/BFS to mark all nodes reachable from a start node.

```java
// Example: Union-Find for cycle detection in undirected graph
class UnionFind {
    int[] parent;
    UnionFind(int n) {
        parent = new int[n];
        for (int i = 0; i < n; i++) parent[i] = i;
    }

    int find(int x) {
        if (parent[x] != x) parent[x] = find(parent[x]);
        return parent[x];
    }

    boolean union(int x, int y) {
        int px = find(x), py = find(y);
        if (px == py) return false; // cycle detected
        parent[px] = py;
        return true;
    }
}
```

## Practice Problems

### 🐉 Easy

1. [1971. Find if Path Exists in Graph](https://leetcode.com/problems/find-if-path-exists-in-graph)
2. [1791. Find Center of Star Graph](https://leetcode.com/problems/find-center-of-star-graph)
3. [997. Find the Town Judge](https://leetcode.com/problems/find-the-town-judge)

### 🦧 Medium

1. [207. Course Schedule](https://leetcode.com/problems/course-schedule)
2. [210. Course Schedule II](https://leetcode.com/problems/course-schedule-ii/)
3. [277. Find the Celebrity](https://leetcode.com/problems/find-the-celebrity)
4. [399. Evaluate Division](https://leetcode.com/problems/evaluate-division)
5. [547. Number of Provinces](https://leetcode.com/problems/number-of-provinces)
6. [133. Clone Graph](https://leetcode.com/problems/clone-graph)
7. [2101. Detonate the Maximum Bombs](https://leetcode.com/problems/detonate-the-maximum-bombs)
8. [787. Cheapest Flights Within K Stops](https://leetcode.com/problems/cheapest-flights-within-k-stops)
9. [785. Is Graph Bipartite?](https://leetcode.com/problems/is-graph-bipartite)

# 🎯 Wrapping Up

Graphs are **maps of possibilities**. BFS spreads out like waves, DFS dives deep like an explorer, Dijkstra finds the fastest roads, and Topological Sort orders your tasks. Once you **internalize these patterns**, graph problems feel like navigating a city you know by heart.

# 📚 Extra Materials

- [Bellman-Ford Algorithm](https://www.geeksforgeeks.org/dsa/bellman-ford-algorithm-dp-23/)
- [Floyd Warshall Algorithm](https://www.geeksforgeeks.org/dsa/floyd-warshall-algorithm-dp-16/)
- [Introduction to Disjoint Set (Union-Find Data Structure)](https://www.geeksforgeeks.org/dsa/introduction-to-disjoint-set-data-structure-or-union-find-algorithm/)
