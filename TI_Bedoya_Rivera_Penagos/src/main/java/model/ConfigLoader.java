package model;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import exceptions.InvalidConfigurationException;
import exceptions.InvalidMapException;
import model.structures.HashTable;
import model.structures.LinkedList;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;

/**
 * Loads the initial configuration from JSON files (RF-15) with Gson. Every error is reported as an
 * {@link InvalidConfigurationException} whose message names the file, and nothing partial is
 * returned.
 * <p>File formats (Position(x, y): x = column, y = row):</p>
 * <pre>
 * map.json      {"grid": [[0,0,0],[1,1,0],[0,0,0]], "center": {"x":0,"y":0}}
 *               codes 0..4 (see {@link CellType}); "center" (Monitoring Center) is optional: by
 *               default it is the first walkable cell, row by row
 * routes.json   {"routes": [{"from":{"x":0,"y":0}, "to":{"x":1,"y":0}, "distance":1.0}]}
 * vehicles.json {"vehicles": [{"id":"VEH-1", "type":"PATROL", "x":0, "y":0}]}
 * </pre>
 */
public class ConfigLoader {

    public ConfigLoader() {
        // stateless
    }

    /**
     * Reads the map matrix.
     * <p>Time: O(W·H) to parse and build the map. Space: O(W·H).</p>
     *
     * @throws InvalidConfigurationException if the file does not exist, is not valid JSON, has no
     *                                       "grid" field, is not rectangular or has an unknown code
     */
    public CityMap loadMap(String path) {
        JsonObject root = readObject(path);
        JsonArray rows = requireArray(root, "grid", path);
        int[][] grid = new int[rows.size()][];
        try {
            for (int y = 0; y < rows.size(); y++) {
                JsonArray row = rows.get(y).getAsJsonArray();
                grid[y] = new int[row.size()];
                for (int x = 0; x < row.size(); x++) {
                    grid[y][x] = row.get(x).getAsInt();
                }
            }
            return new CityMap(grid);
        } catch (RuntimeException e) {
            throw invalid(path, "mapa inválido: " + e.getMessage());
        }
    }

    /**
     * Reads the routes (edges of the city graph, RF29). Every route must join two different
     * walkable cells of the map and have a positive, finite distance.
     * <p>Time: O(R) for R routes. Space: O(R).</p>
     *
     * @throws InvalidConfigurationException if the file is invalid or a route references a zone that
     *                                       does not exist ("La ruta referencia una zona inexistente")
     */
    public LinkedList<Route> loadRoutes(String path, CityMap map) {
        if (map == null) {
            throw invalid(path, "se necesita el mapa para validar las rutas");
        }
        JsonObject root = readObject(path);
        JsonArray items = requireArray(root, "routes", path);
        LinkedList<Route> routes = new LinkedList<>();
        for (int i = 0; i < items.size(); i++) {
            try {
                JsonObject item = items.get(i).getAsJsonObject();
                Position from = readPosition(item.getAsJsonObject("from"));
                Position to = readPosition(item.getAsJsonObject("to"));
                double distance = item.get("distance").getAsDouble();
                if (!map.isWalkable(from) || !map.isWalkable(to)) {
                    throw invalid(path, "la ruta " + i + " referencia una zona inexistente: " + from + " -> " + to);
                }
                if (from.equals(to)) {
                    throw invalid(path, "la ruta " + i + " une una zona consigo misma: " + from);
                }
                if (!(distance > 0) || Double.isInfinite(distance)) {
                    throw invalid(path, "la ruta " + i + " debe tener una distancia positiva: " + distance);
                }
                routes.addLast(new Route(from, to, distance));
            } catch (InvalidConfigurationException e) {
                throw e;
            } catch (RuntimeException e) {
                throw invalid(path, "la ruta " + i + " está incompleta o mal formada");
            }
        }
        return routes;
    }

    /**
     * Reads the vehicles. They start AVAILABLE and without an assigned incident.
     * <p>Time: best O(1) (the first vehicle is invalid and the load stops), average O(V) (duplicate IDs
     * are detected with the custom {@link HashTable} in O(1) average each), worst O(V²) if every ID
     * collided in one bucket. Space: O(V).</p>
     *
     * @throws InvalidConfigurationException if the file is invalid, an ID is repeated, a type is
     *                                       unknown or a vehicle is outside the map or on an obstacle
     */
    public LinkedList<Vehicle> loadVehicles(String path, CityMap map) {
        if (map == null) {
            throw invalid(path, "se necesita el mapa para validar los vehículos");
        }
        JsonObject root = readObject(path);
        JsonArray items = requireArray(root, "vehicles", path);
        LinkedList<Vehicle> vehicles = new LinkedList<>();
        HashTable<String, Boolean> seenIds = new HashTable<>();
        for (int i = 0; i < items.size(); i++) {
            try {
                JsonObject item = items.get(i).getAsJsonObject();
                String id = item.get("id").getAsString();
                String typeName = item.get("type").getAsString();
                Position position = new Position(item.get("x").getAsInt(), item.get("y").getAsInt());
                if (id.isBlank()) {
                    throw invalid(path, "el vehículo " + i + " no tiene ID");
                }
                if (seenIds.containsKey(id)) {
                    throw invalid(path, "el ID de vehículo " + id + " está repetido");
                }
                VehicleType type = parseType(typeName, path);
                if (!map.isWalkable(position)) {
                    throw invalid(path, "el vehículo " + id + " está fuera del mapa o sobre un obstáculo: " + position);
                }
                seenIds.put(id, Boolean.TRUE);
                vehicles.addLast(new Vehicle(id, type, position));
            } catch (InvalidConfigurationException e) {
                throw e;
            } catch (RuntimeException e) {
                throw invalid(path, "el vehículo " + i + " está incompleto o mal formado");
            }
        }
        return vehicles;
    }

    /**
     * Loads the three files and builds the city graph (CyED RF29), then validates with BFS from the
     * Monitoring Center that every zone is reachable (CyED RF30). If any file is invalid, the whole load
     * is rejected and the message names the file that failed; no partial configuration is returned.
     * <p>Time: O(W·H + R + V) to read, O(V²) to build the adjacency matrix and O(V + E) for the BFS.
     * Best, average and worst case are the same: every cell, route and vehicle is read once.
     * Space: O(V²) for the matrix.</p>
     *
     * @throws InvalidConfigurationException if a file is invalid or the Monitoring Center is not a
     *                                       walkable cell of the map
     * @throws InvalidMapException           if some zone cannot be reached from the Monitoring Center;
     *                                       the message names the disconnected vertices
     */
    public SimulationConfig loadAll(String mapPath, String routesPath, String vehiclesPath) {
        CityMap map = loadMap(mapPath);
        LinkedList<Route> routes = loadRoutes(routesPath, map);
        LinkedList<Vehicle> vehicles = loadVehicles(vehiclesPath, map);
        Position center = loadCenter(mapPath, map);
        RoadNetworkAnalyzer network = new RoadNetworkAnalyzer(map, center, routes);
        network.validateMap();
        return new SimulationConfig(map, routes, vehicles, network);
    }

    /**
     * Reads the optional "center" of map.json; without it, the first walkable cell (row by row).
     * <p>Time: O(1) with the field, O(W·H) worst case without it. Space: O(1).</p>
     */
    private Position loadCenter(String path, CityMap map) {
        JsonObject root = readObject(path);
        JsonElement element = root.get("center");
        if (element == null || element.isJsonNull()) {
            for (int y = 0; y < map.getHeight(); y++) {
                for (int x = 0; x < map.getWidth(); x++) {
                    if (map.isWalkable(x, y)) {
                        return new Position(x, y);
                    }
                }
            }
            throw invalid(path, "el mapa no tiene celdas transitables para el Centro de Monitoreo");
        }
        Position center;
        try {
            center = readPosition(element.getAsJsonObject());
        } catch (RuntimeException e) {
            throw invalid(path, "el centro de monitoreo está mal formado");
        }
        if (!map.isWalkable(center)) {
            throw invalid(path, "el Centro de Monitoreo " + center + " debe estar en una celda transitable");
        }
        return center;
    }

    // ------------------------------------------------------------ helpers

    private JsonObject readObject(String path) {
        if (path == null || path.isBlank()) {
            throw new InvalidConfigurationException("La ruta del archivo de configuración no puede estar vacía.");
        }
        String content;
        try {
            content = Files.readString(Path.of(path), StandardCharsets.UTF_8);
        } catch (NoSuchFileException e) {
            throw invalid(path, "el archivo no existe");
        } catch (IOException | RuntimeException e) {
            throw invalid(path, "no se pudo leer el archivo");
        }
        try {
            JsonElement element = JsonParser.parseString(content);
            if (!element.isJsonObject()) {
                throw invalid(path, "el contenido debe ser un objeto JSON");
            }
            return element.getAsJsonObject();
        } catch (JsonParseException | IllegalStateException e) {
            throw invalid(path, "el JSON está mal formado");
        }
    }

    private JsonArray requireArray(JsonObject root, String field, String path) {
        JsonElement element = root.get(field);
        if (element == null || !element.isJsonArray()) {
            throw invalid(path, "falta el arreglo \"" + field + "\"");
        }
        return element.getAsJsonArray();
    }

    private Position readPosition(JsonObject object) {
        return new Position(object.get("x").getAsInt(), object.get("y").getAsInt());
    }

    private VehicleType parseType(String name, String path) {
        try {
            return VehicleType.valueOf(name.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw invalid(path, "tipo de vehículo desconocido: " + name);
        }
    }

    private InvalidConfigurationException invalid(String path, String detail) {
        String fileName = path == null ? "?" : Path.of(path).getFileName().toString();
        return new InvalidConfigurationException("Configuración inválida en " + fileName + ": " + detail + ".");
    }
}
