package view;

/**
 * Geometry of the binary tree drawn on a canvas: where the center of each node goes and how big the
 * nodes are. A node is placed by its in-order column (x) and its depth (y), so it never overlaps another
 * node. It does not use JavaFX, so it is tested with plain JUnit. Immutable.
 */
public final class TreeGeometry {

    /** Largest radius of a node, so a tree with few nodes does not look huge. */
    static final double MAX_RADIUS = 22;
    /** Smallest radius of a node, so the ID can still be read with many nodes. */
    static final double MIN_RADIUS = 8;

    private final double columnWidth;
    private final double levelHeight;
    private final double radius;

    /**
     * @param nodeCount number of nodes of the tree (the number of columns)
     * @param levels    height of the tree in levels (the number of rows)
     * @param width     width of the canvas in pixels
     * @param height    height of the canvas in pixels
     * @throws IllegalArgumentException if the counts or the canvas size are negative
     */
    public TreeGeometry(int nodeCount, int levels, double width, double height) {
        if (nodeCount < 0 || levels < 0) {
            throw new IllegalArgumentException("El árbol no puede tener un número negativo de nodos ("
                    + nodeCount + ") ni de niveles (" + levels + ").");
        }
        if (width < 0 || height < 0) {
            throw new IllegalArgumentException("El tamaño del lienzo no puede ser negativo: " + width + " x " + height + ".");
        }
        this.columnWidth = nodeCount == 0 ? 0 : width / nodeCount;
        this.levelHeight = levels == 0 ? 0 : height / levels;
        double fit = Math.min(columnWidth, levelHeight) * 0.4;
        this.radius = Math.max(MIN_RADIUS, Math.min(MAX_RADIUS, fit));
    }

    /** @return x pixel of the center of the node in that in-order column. Time O(1). */
    public double centerX(int column) {
        return columnWidth * column + columnWidth / 2;
    }

    /** @return y pixel of the center of the node at that depth (the root is at depth 0). Time O(1). */
    public double centerY(int depth) {
        return levelHeight * depth + levelHeight / 2;
    }

    /** @return radius of every node in pixels. Time O(1). */
    public double getRadius() {
        return radius;
    }
}
