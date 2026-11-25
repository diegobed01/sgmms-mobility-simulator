package view.sprites;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import model.Direction;
import model.Position;

/**
 * Sprite of the operator. It has one image per direction (up, down, left, right), so it looks to where it
 * moved the last time.
 */
public class OperatorSprite extends Sprite {

    private final Direction facing;

    /**
     * @param facing direction it looks to; null means it has not moved yet and looks down
     * @throws IllegalArgumentException if the position is null
     */
    public OperatorSprite(Position position, Direction facing) {
        super(position);
        this.facing = facing == null ? Direction.DOWN : facing;
    }

    public Direction getFacing() {
        return facing;
    }

    /** @return "operator_up", "operator_down", "operator_left" or "operator_right". */
    @Override
    public String getImageName() {
        return "operator_" + facing.name().toLowerCase();
    }

    @Override
    public Color getFallbackColor() {
        return Color.web("#1a73e8");
    }

    @Override
    public double getScale() {
        return 0.9;
    }

    /** Without an image the operator is a circle, as before the sprites. */
    @Override
    protected void drawFallback(GraphicsContext gc, double x, double y, double side) {
        gc.setFill(getFallbackColor());
        gc.fillOval(x, y, side, side);
        gc.setStroke(Color.WHITE);
        gc.setLineWidth(2);
        gc.strokeOval(x, y, side, side);
    }
}
