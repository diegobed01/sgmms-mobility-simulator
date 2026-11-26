package model.structures;

import java.io.Serializable;

/**
 * Result of Prim or Kruskal: the chosen edges and their total weight. If the graph is disconnected
 * the result is a minimum spanning forest (one tree per connected component).
 *
 * @param <T> vertex type
 */
public class MinimumSpanningTree<T> implements Serializable {
    private static final long serialVersionUID = 1L;

    private final LinkedList<Edge<T>> edges;
    private final double totalWeight;
    private final int treeCount;
    private final int vertexCount;

    MinimumSpanningTree(LinkedList<Edge<T>> edges, double totalWeight, int treeCount, int vertexCount) {
        this.edges = edges;
        this.totalWeight = totalWeight;
        this.treeCount = treeCount;
        this.vertexCount = vertexCount;
    }

    /** @return the edges of the tree (or forest). Time O(1). */
    public LinkedList<Edge<T>> getEdges() {
        return edges;
    }

    /** @return sum of the weights of the chosen edges. Time: best, average and worst O(1) (stored value). Space O(1). */
    public double getTotalWeight() {
        return totalWeight;
    }

    /** @return number of trees: 1 if the graph is connected, one per component otherwise. Time O(1). */
    public int getTreeCount() {
        return treeCount;
    }

    /** @return true if it is a single tree that reaches every vertex (V - 1 edges). Time O(1). */
    public boolean isSpanningTree() {
        return vertexCount == 0 || edges.size() == vertexCount - 1;
    }

    /**
     * @return true if an edge joins the two vertices, in any order.
     * <p>Time: best O(1) (it is the first edge of the list), average O(V) (it walks the V - 1 edges of the
     * tree until it finds it), worst O(V) (absent edge). Space O(1).</p>
     */
    public boolean containsEdge(T a, T b) {
        for (Edge<T> e : edges) {
            if (e.connects(a, b)) {
                return true;
            }
        }
        return false;
    }
}
