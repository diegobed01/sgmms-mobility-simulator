package view.sprites;

import exceptions.InvalidPositionException;
import model.CityMap;
import model.Direction;
import model.Position;
import model.Vehicle;
import model.structures.LinkedList;

/**
 * Creates the sprites of the map (Factory). The renderer asks for "the sprite of this cell / this vehicle"
 * and receives a {@link Sprite}; it never needs to know which subclass was built.
 */
public final class SpriteFactory {

    private SpriteFactory() {
    }

    /**
     * Sprite of one cell. Time O(1). Space O(1).
     *
     * @throws InvalidPositionException if the cell is outside the map
     * @throws IllegalArgumentException if the map is null
     */
    public static Sprite forCell(CityMap map, int x, int y) throws InvalidPositionException {
        if (map == null) {
            throw new IllegalArgumentException("Se necesita un mapa para crear los sprites de las celdas.");
        }
        return new TileSprite(new Position(x, y), map.getCellType(x, y));
    }

    /**
     * Sprites of every cell, row by row.
     * <p>Time: O(w * h). Space: O(w * h).</p>
     *
     * @throws IllegalArgumentException if the map is null
     */
    public static LinkedList<Sprite> forMap(CityMap map) {
        if (map == null) {
            throw new IllegalArgumentException("Se necesita un mapa para crear los sprites de las celdas.");
        }
        LinkedList<Sprite> tiles = new LinkedList<>();
        for (int y = 0; y < map.getHeight(); y++) {
            for (int x = 0; x < map.getWidth(); x++) {
                tiles.addLast(forCell(map, x, y));
            }
        }
        return tiles;
    }

    /** Sprite of the operator looking to the given direction (null = down). Time O(1). */
    public static Sprite forOperator(Position position, Direction facing) {
        return new OperatorSprite(position, facing);
    }

    /** Sprite of a vehicle. Time O(1). @throws IllegalArgumentException if the vehicle is null */
    public static Sprite forVehicle(Vehicle vehicle) {
        if (vehicle == null) {
            throw new IllegalArgumentException("El vehículo del sprite no puede ser nulo.");
        }
        return new VehicleSprite(vehicle);
    }
}
