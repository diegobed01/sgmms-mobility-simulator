package model;

import exceptions.InvalidMapException;

/** Kind of cell of the map matrix. */
public enum CellType {
    ROAD(0),
    OBSTACLE(1),
    RESIDENTIAL(2),
    COMMERCIAL(3),
    MAIN_ROAD(4);

    private final int code;

    CellType(int code) {
        this.code = code;
    }

    public int getCode() {
        return code;
    }

    /**
     * Converts a matrix code into its cell type.
     * <p>Time: O(1) (five constants). Space: O(1).</p>
     *
     * @throws InvalidMapException if the code is not between 0 and 4
     */
    public static CellType fromCode(int code) throws InvalidMapException {
        for (CellType type : values()) {
            if (type.code == code) {
                return type;
            }
        }
        throw new InvalidMapException("Código de celda desconocido: " + code + " (se esperaba un valor entre 0 y 4).");
    }
}
