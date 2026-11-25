package model.structures;

import java.io.Serializable;

/**
 * Disjoint-set (Union-Find) structure over the elements 0..n-1, used by Kruskal.
 * It uses <b>union by rank</b> and <b>path compression</b>, so a sequence of m operations costs
 * O(m α(n)), where α is the inverse Ackermann function (α(n) &lt;= 4 for any practical n).
 */
public class UnionFind implements Serializable {
    private static final long serialVersionUID = 1L;

    private final int[] parent;
    private final int[] rank;
    private int count;

    /**
     * Creates n singleton sets {0}, {1}, ..., {n-1}.
     * <p>Time O(n). Space O(n).</p>
     *
     * @throws IllegalArgumentException if n is negative
     */
    public UnionFind(int n) {
        if (n < 0) {
            throw new IllegalArgumentException("The number of elements cannot be negative");
        }
        parent = new int[n];
        rank = new int[n];
        for (int i = 0; i < n; i++) {
            parent[i] = i;
        }
        count = n;
    }

    /**
     * Returns the representative of the set that contains x, compressing the path on the way.
     * <p>Time: best O(1) (x is a root or points to one); worst O(log n) for a single call with
     * union by rank; amortized O(α(n)) with path compression. Space O(1) (iterative).</p>
     *
     * @throws IndexOutOfBoundsException if x is not in 0..n-1
     */
    public int find(int x) {
        checkIndex(x);
        int root = x;
        while (parent[root] != root) {
            root = parent[root];
        }
        // second pass: every node on the path now points directly to the root
        while (parent[x] != root) {
            int next = parent[x];
            parent[x] = root;
            x = next;
        }
        return root;
    }

    /**
     * Joins the sets that contain a and b, hanging the lower-rank root under the higher-rank one.
     * <p>Time: best O(1) (both are roots); average amortized O(α(n)) thanks to union by rank and path
     * compression; worst O(log n) for a single call (rank bounds the height). Space O(1).</p>
     *
     * @return true if they were in different sets (and were joined); false if already together
     * @throws IndexOutOfBoundsException if a or b is not in 0..n-1
     */
    public boolean union(int a, int b) {
        int ra = find(a);
        int rb = find(b);
        if (ra == rb) {
            return false;
        }
        if (rank[ra] < rank[rb]) {
            parent[ra] = rb;
        } else if (rank[ra] > rank[rb]) {
            parent[rb] = ra;
        } else {
            parent[rb] = ra;
            rank[ra]++;
        }
        count--;
        return true;
    }

    /** @return true if a and b are in the same set. Time amortized O(α(n)). */
    public boolean connected(int a, int b) {
        return find(a) == find(b);
    }

    /** @return number of disjoint sets. Time O(1). */
    public int count() {
        return count;
    }

    /** @return number of elements n. Time O(1). */
    public int size() {
        return parent.length;
    }

    private void checkIndex(int x) {
        if (x < 0 || x >= parent.length) {
            throw new IndexOutOfBoundsException("Element: " + x + ", size: " + parent.length);
        }
    }
}
