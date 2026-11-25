package view.sprites;

import javafx.scene.paint.Color;
import model.CellType;
import model.Position;
import view.MapRenderer;

/** Sprite of a map cell: road, main road, obstacle, residential or commercial zone. */
public class TileSprite extends Sprite {

    private final CellType type;

    /**
     * @throws IllegalArgumentException if the position or the type is null
     */
    public TileSprite(Position position, CellType type) {
        super(position);
        if (type == null) {
            throw new IllegalArgumentException("El tipo de celda del sprite no puede ser nulo.");
        }
        this.type = type;
    }

    public CellType getType() {
        return type;
    }

    /** @return "road", "main_road", "obstacle", "residential" or "commercial". */
    @Override
    public String getImageName() {
        return type.name().toLowerCase();
    }

    @Override
    public Color getFallbackColor() {
        return MapRenderer.colorOf(type);
    }
}
