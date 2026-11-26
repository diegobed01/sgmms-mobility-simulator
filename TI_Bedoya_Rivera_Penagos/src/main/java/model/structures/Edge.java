package model.structures;

import java.io.Serializable;
import java.util.Objects;

/**
 * Undirected weighted edge {source, target} returned by the graph (for example, the edges of a
 * minimum spanning tree). Two edges are equal if they join the same pair of vertices, in any order,
 * with the same weight.
 *
 * @param <T> vertex type
 */
public final class Edge<T> implements Serializable {
    private static final long serialVersionUID = 1L;

    private final T source;
    private final T target;
    private final double weight;

    /**
     * Creates the undirected edge {source, target} with its weight.
     * <p>Time: best, average and worst O(1). Space: O(1).</p>
     */
    public Edge(T source, T target, double weight) {
        this.source = source;
        this.target = target;
        this.weight = weight;
    }

    public T getSource() {
        return source;
    }

    public T getTarget() {
        return target;
    }

    public double getWeight() {
        return weight;
    }

    /** @return true if the edge joins the two vertices, in any order. Time: best, average and worst O(1) (at most four comparisons). Space O(1). */
    public boolean connects(T a, T b) {
        return (Objects.equals(source, a) && Objects.equals(target, b))
                || (Objects.equals(source, b) && Objects.equals(target, a));
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Edge<?> other)) {
            return false;
        }
        boolean sameEnds = (Objects.equals(source, other.source) && Objects.equals(target, other.target))
                || (Objects.equals(source, other.target) && Objects.equals(target, other.source));
        return sameEnds && Double.compare(weight, other.weight) == 0;
    }

    @Override
    public int hashCode() {
        // symmetric in source and target, so {a, b} and {b, a} have the same hash
        return Objects.hashCode(source) + Objects.hashCode(target) + Double.hashCode(weight);
    }

    @Override
    public String toString() {
        return source + " - " + target + " (" + weight + ")";
    }
}
