package view.sprites;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.paint.Color;
import model.Position;
import view.MapGeometry;

/**
 * Graphic element of the map drawn with an image (sprite). It is the base of a small hierarchy:
 * {@link TileSprite} (cells), {@link OperatorSprite} (the user) and {@link VehicleSprite} (the fleet).
 * <p>
 * {@link #draw} is a Template Method: it computes where the sprite goes, draws its image (or a coloured
 * shape if the image could not be loaded) and finally lets each subclass add its own details. The
 * subclasses only say WHICH image, HOW BIG and WHICH colour, so the renderer can draw any of them through
 * a {@code Sprite} reference (polymorphism) without asking what it is.
 * </p>
 */
public abstract class Sprite {

    private final Position position;

    /**
     * @throws IllegalArgumentException if the position is null
     */
    protected Sprite(Position position) {
        if (position == null) {
            throw new IllegalArgumentException("Un sprite necesita una posición en el mapa.");
        }
        this.position = position;
    }

    public Position getPosition() {
        return position;
    }

    /** @return name of the image in /sprites, without the extension (e.g. "ambulance"). */
    public abstract String getImageName();

    /** @return colour used when the image is not available. */
    public abstract Color getFallbackColor();

    /** @return part of the cell that the sprite covers, between 0 (nothing) and 1 (the whole cell). */
    public double getScale() {
        return 1.0;
    }

    /**
     * Rectangle where the sprite is drawn: centred in its cell and scaled with {@link #getScale()}.
     * <p>Time: O(1). Space: O(1).</p>
     *
     * @return {x, y, side} in pixels
     */
    public final double[] bounds(MapGeometry geometry) {
        double cell = geometry.getCellSize();
        double side = cell * getScale();
        double margin = (cell - side) / 2;
        return new double[]{geometry.cellX(position.getX()) + margin, geometry.cellY(position.getY()) + margin, side};
    }

    /**
     * Rectangle of the sprite when {@code slots} sprites share the cell (for example two vehicles that crashed):
     * the cell is split in a small grid and this sprite takes the place {@code slot}, so none of them hides
     * the others. With one slot it is the same as {@link #bounds(MapGeometry)}.
     * <p>Time: O(1). Space: O(1).</p>
     *
     * @return {x, y, side} in pixels
     */
    public final double[] bounds(MapGeometry geometry, int slot, int slots) {
        if (slots <= 1) {
            return bounds(geometry);
        }
        int columns = (int) Math.ceil(Math.sqrt(slots));
        double part = geometry.getCellSize() / columns;
        double side = part * getScale();
        double margin = (part - side) / 2;
        return new double[]{geometry.cellX(position.getX()) + (slot % columns) * part + margin,
                geometry.cellY(position.getY()) + (slot / columns) * part + margin, side};
    }

    /**
     * Draws the sprite (Template Method). Time: O(1). Space: O(1).
     *
     * @param sheet where the images are taken from; null draws only the fallback shapes
     */
    public final void draw(GraphicsContext gc, MapGeometry geometry, SpriteSheet sheet) {
        draw(gc, geometry, sheet, 0, 1);
    }

    /**
     * Draws the sprite in its place of a cell shared by {@code slots} sprites (see {@link #bounds(MapGeometry, int, int)}).
     * Time: O(1). Space: O(1).
     */
    public final void draw(GraphicsContext gc, MapGeometry geometry, SpriteSheet sheet, int slot, int slots) {
        double[] box = bounds(geometry, slot, slots);
        Image image = sheet == null ? null : sheet.getImage(getImageName());
        if (image != null) {
            gc.drawImage(image, box[0], box[1], box[2], box[2]);
        } else {
            drawFallback(gc, box[0], box[1], box[2]);
        }
        drawDetails(gc, box[0], box[1], box[2]);
    }

    /** Shape drawn when there is no image: a square of the fallback colour. Subclasses may change it. */
    protected void drawFallback(GraphicsContext gc, double x, double y, double side) {
        gc.setFill(getFallbackColor());
        gc.fillRect(x, y, side, side);
    }

    /** Hook for extra marks on top of the image (nothing by default). */
    protected void drawDetails(GraphicsContext gc, double x, double y, double side) {
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "[" + getImageName() + " en " + position + "]";
    }
}
