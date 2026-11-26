package model.structures;

import java.io.Serializable;
import java.util.Comparator;
import java.util.Objects;

public class BinarySearchTree<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    private static class Node<T> implements Serializable {
        private static final long serialVersionUID = 1L;
        private T value;
        private Node<T> left;
        private Node<T> right;

        Node(T value) {
            this.value = value;
        }
    }

    private final Comparator<? super T> comparator;
    private Node<T> root;
    private int size;

    public BinarySearchTree(Comparator<? super T> comparator) {
        this.comparator = Objects.requireNonNull(comparator, "comparator");
    }

    /**
     * Inserts an element.
     * <p>Time: O(h), where h is the height: O(log n) when balanced, O(n) when
     * degenerate. Space O(1) (iterative).</p>
     *
     * @return false if an equal element already existed
     */
    public boolean insert(T value) {
        Objects.requireNonNull(value, "value");
        if (root == null) {
            root = new Node<>(value);
            size++;
            return true;
        }
        Node<T> current = root;
        while (true) {
            int cmp = comparator.compare(value, current.value);
            if (cmp == 0) {
                return false;
            }
            if (cmp < 0) {
                if (current.left == null) {
                    current.left = new Node<>(value);
                    break;
                }
                current = current.left;
            } else {
                if (current.right == null) {
                    current.right = new Node<>(value);
                    break;
                }
                current = current.right;
            }
        }
        size++;
        return true;
    }

    /** Time O(h). @return true if the element is in the tree */
    public boolean contains(T value) {
        Node<T> current = root;
        while (current != null) {
            int cmp = comparator.compare(value, current.value);
            if (cmp == 0) {
                return true;
            }
            current = cmp < 0 ? current.left : current.right;
        }
        return false;
    }

    /**
     * Removes an element.
     * <p>Time O(h). Covers the three cases: leaf, one child, two children
     * (replaced by its in-order successor).</p>
     *
     * @return true if it existed and was removed
     */
    public boolean remove(T value) {
        int before = size;
        root = remove(root, value);
        return size < before;
    }

    private Node<T> remove(Node<T> node, T value) {
        if (node == null) {
            return null;
        }
        int cmp = comparator.compare(value, node.value);
        if (cmp < 0) {
            node.left = remove(node.left, value);
        } else if (cmp > 0) {
            node.right = remove(node.right, value);
        } else {
            size--;
            if (node.left == null) {
                return node.right;
            }
            if (node.right == null) {
                return node.left;
            }
            Node<T> successor = node.right;
            while (successor.left != null) {
                successor = successor.left;
            }
            node.value = successor.value;
            size++; // the recursive call below decrements it again
            node.right = remove(node.right, successor.value);
        }
        return node;
    }

    /** @return the element with the highest priority (rightmost), or null if empty. Time O(h). */
    public T max() {
        if (root == null) {
            return null;
        }
        Node<T> current = root;
        while (current.right != null) {
            current = current.right;
        }
        return current.value;
    }

    /** @return elements from highest to lowest priority (reverse in-order). Time O(n). */
    public LinkedList<T> toListDescending() {
        LinkedList<T> result = new LinkedList<>();
        fillDescending(root, result);
        return result;
    }

    private void fillDescending(Node<T> node, LinkedList<T> out) {
        if (node == null) {
            return;
        }
        fillDescending(node.right, out);
        out.addLast(node.value);
        fillDescending(node.left, out);
    }

    /**
     * Height of the tree counted in levels: 0 when empty, 1 with only the root.
     * <p>Time O(n): it visits every node. Space O(h) for the recursion.</p>
     */
    public int height() {
        return height(root);
    }

    private int height(Node<T> node) {
        if (node == null) {
            return 0;
        }
        return 1 + Math.max(height(node.left), height(node.right));
    }

    /**
     * Describes where every node is, so a view can draw the tree without touching its nodes (MVC).
     * The column of a node is its index in the in-order traversal (so the left subtree is always drawn
     * to the left of its parent) and its depth is its distance to the root.
     * <p>The root is always the first element; the order of the others is not relevant for drawing.</p>
     * <p>Time O(n): a single in-order traversal. Space O(n) for the result and O(h) for the recursion.</p>
     *
     * @return one {@link TreeNodeInfo} per element; an empty list if the tree is empty
     */
    public LinkedList<TreeNodeInfo<T>> layout() {
        LinkedList<TreeNodeInfo<T>> result = new LinkedList<>();
        if (root == null) {
            return result;
        }
        int[] nextColumn = {0};
        int rootColumn = placeChildren(root, 0, nextColumn, result);
        result.addFirst(new TreeNodeInfo<>(root.value, rootColumn, 0, -1, -1));
        return result;
    }

    /**
     * Gives a column to every node of the subtree (in-order) and adds the info of the CHILDREN of
     * {@code node}; the info of {@code node} itself is added by its parent, who is the one that knows
     * the parent column.
     *
     * @return the column given to {@code node}
     */
    private int placeChildren(Node<T> node, int depth, int[] nextColumn, LinkedList<TreeNodeInfo<T>> out) {
        int leftColumn = node.left == null ? -1 : placeChildren(node.left, depth + 1, nextColumn, out);
        int column = nextColumn[0]++;
        int rightColumn = node.right == null ? -1 : placeChildren(node.right, depth + 1, nextColumn, out);
        if (node.left != null) {
            out.addLast(new TreeNodeInfo<>(node.left.value, leftColumn, depth + 1, column, depth));
        }
        if (node.right != null) {
            out.addLast(new TreeNodeInfo<>(node.right.value, rightColumn, depth + 1, column, depth));
        }
        return column;
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }
}
