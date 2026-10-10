package model;

/**
 * Cell types of the city grid. The numeric codes match the JSON map format:
 * <pre>
 * 0 = road, 1 = obstacle, 2 = residential, 3 = commercial, 4 = main road
 * </pre>
 */
public enum CellType {
    ROAD,
    OBSTACLE,
    RESIDENTIAL,
    COMMERCIAL,
    MAIN_ROAD
}
