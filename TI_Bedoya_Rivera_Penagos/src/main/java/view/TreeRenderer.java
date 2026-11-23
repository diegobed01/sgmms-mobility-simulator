package view;

import javafx.geometry.VPos;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.TextAlignment;
import model.Incident;
import model.Severity;
import model.structures.LinkedList;
import model.structures.TreeNodeInfo;

/**
 * Draws the priority BST of the active incidents (screen "Árbol binario", APO II Entrega 3).
 * It only READS the layout that the model gives it: it never touches the tree nor the controller (MVC).
 * <p>
 * Each node is a circle coloured by severity with the incident ID inside; the edges join every node
 * with its parent. The incident with the highest priority (the rightmost node) gets a thicker border.
 * </p>
 */
public class TreeRenderer {

    private static final Color BACKGROUND = Color.web("#f1f3f4");
    private static final Color EDGE = Color.web("#5f6368");
    private static final Color TEXT = Color.WHITE;
    private static final Color HIGHLIGHT = Color.web("#1a73e8");

    /**
     * Colour of each severity. Time: O(1). Space: O(1).
     *
     * @throws IllegalArgumentException if the severity is null
     */
    public static Color colorOf(Severity severity) {
        if (severity == null) {
            throw new IllegalArgumentException("La gravedad no puede ser nula.");
        }
        switch (severity) {
            case HIGH:
                return Color.web("#d93025");
            case MEDIUM:
                return Color.web("#f29900");
            case LOW:
                return Color.web("#1e8e3e");
            default:
                return EDGE;
        }
    }

    /**
     * Repaints the whole canvas.
     * <p>Time: O(n) for n nodes. Space: O(1).</p>
     *
     * @param gc     graphics context of the canvas
     * @param width  width of the canvas in pixels
     * @param height height of the canvas in pixels
     * @param nodes  layout of the tree (from {@code IncidentManager.getPriorityTreeLayout()}); null or empty
     *               leaves only the background and a message
     * @param levels height of the tree in levels
     */
    public void draw(GraphicsContext gc, double width, double height,
                     LinkedList<TreeNodeInfo<Incident>> nodes, int levels) {
        gc.setFill(BACKGROUND);
        gc.fillRect(0, 0, width, height);
        if (nodes == null || nodes.isEmpty()) {
            gc.setFill(EDGE);
            gc.setTextAlign(TextAlignment.CENTER);
            gc.setTextBaseline(VPos.CENTER);
            gc.fillText("No hay incidentes activos", width / 2, height / 2);
            return;
        }
        TreeGeometry geometry = new TreeGeometry(nodes.size(), levels, width, height);
        drawEdges(gc, nodes, geometry);
        drawNodes(gc, nodes, geometry, maxColumn(nodes));
    }

    private void drawEdges(GraphicsContext gc, LinkedList<TreeNodeInfo<Incident>> nodes, TreeGeometry geometry) {
        gc.setStroke(EDGE);
        gc.setLineWidth(1.5);
        for (TreeNodeInfo<Incident> node : nodes) {
            if (!node.isRoot()) {
                gc.strokeLine(geometry.centerX(node.getParentColumn()), geometry.centerY(node.getParentDepth()),
                        geometry.centerX(node.getColumn()), geometry.centerY(node.getDepth()));
            }
        }
    }

    private void drawNodes(GraphicsContext gc, LinkedList<TreeNodeInfo<Incident>> nodes, TreeGeometry geometry,
                           int highestPriorityColumn) {
        double r = geometry.getRadius();
        gc.setFont(Font.font(Math.max(8, r * 0.55)));
        gc.setTextAlign(TextAlignment.CENTER);
        gc.setTextBaseline(VPos.CENTER);
        for (TreeNodeInfo<Incident> node : nodes) {
            double x = geometry.centerX(node.getColumn());
            double y = geometry.centerY(node.getDepth());
            Incident incident = node.getValue();
            gc.setFill(colorOf(incident.getSeverity()));
            gc.fillOval(x - r, y - r, 2 * r, 2 * r);
            boolean top = node.getColumn() == highestPriorityColumn;
            gc.setStroke(top ? HIGHLIGHT : Color.WHITE);
            gc.setLineWidth(top ? 4 : 1.5);
            gc.strokeOval(x - r, y - r, 2 * r, 2 * r);
            gc.setFill(TEXT);
            gc.fillText(shortId(incident.getId()), x, y);
        }
    }

    /** The highest priority is the rightmost node of the BST, i.e. the largest in-order column. */
    private static int maxColumn(LinkedList<TreeNodeInfo<Incident>> nodes) {
        int max = -1;
        for (TreeNodeInfo<Incident> node : nodes) {
            max = Math.max(max, node.getColumn());
        }
        return max;
    }

    /** "INC-12" is drawn as "12" so it fits inside the circle. */
    static String shortId(String id) {
        if (id == null) {
            return "?";
        }
        int dash = id.lastIndexOf('-');
        return dash >= 0 && dash < id.length() - 1 ? id.substring(dash + 1) : id;
    }
}
