package model.structures;

/**
 * Read-only picture of one node of a {@link BinarySearchTree}, used to draw the tree (APO II, Entrega 3).
 * It exposes the value and where the node sits in the tree, but never the internal links, so whoever
 * receives it cannot change the tree. Immutable.
 * <ul>
 *   <li>{@code column}: position of the node in the in-order traversal (0 = leftmost). Two nodes never
 *   share a column, so the drawing never overlaps.</li>
 *   <li>{@code depth}: distance to the root (the root has depth 0).</li>
 *   <li>{@code parentColumn} / {@code parentDepth}: where the parent is, or -1 for the root.</li>
 * </ul>
 *
 * @param <T> type of the stored value
 */
public final class TreeNodeInfo<T> {

    private final T value;
    private final int column;
    private final int depth;
    private final int parentColumn;
    private final int parentDepth;

    public TreeNodeInfo(T value, int column, int depth, int parentColumn, int parentDepth) {
        this.value = value;
        this.column = column;
        this.depth = depth;
        this.parentColumn = parentColumn;
        this.parentDepth = parentDepth;
    }

    public T getValue() {
        return value;
    }

    public int getColumn() {
        return column;
    }

    public int getDepth() {
        return depth;
    }

    public int getParentColumn() {
        return parentColumn;
    }

    public int getParentDepth() {
        return parentDepth;
    }

    /** @return true if this node is the root (it has no parent). Time O(1). */
    public boolean isRoot() {
        return parentColumn < 0;
    }

    @Override
    public String toString() {
        // e.g. 50@(3,0): value 50, column 3, depth 0
        return value + "@(" + column + "," + depth + ")";
    }
}
