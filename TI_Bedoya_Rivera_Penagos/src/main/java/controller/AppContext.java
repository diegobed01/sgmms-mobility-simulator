package controller;

import exceptions.InvalidConfigurationException;
import exceptions.SGMMSException;
import model.ConfigLoader;
import model.PersistenceManager;
import model.SimulationState;
import model.SimulationSystem;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * The one simulation that every screen of the application shares (Singleton pattern).
 * <p>
 * The main screen calls {@link #load()} once at startup. It reads {@code json/map.json},
 * {@code json/routes.json} and {@code json/vehicles.json} from the resources (RF-15) and builds a
 * {@link SimulationSystem}. Every window opened afterwards receives that same object, so an incident
 * registered in one screen is seen by the map, the tree, the statistics and the indicators.
 * </p>
 * <p>
 * If the files cannot be read, {@link #get()} returns null and each screen keeps working with its own
 * example data; the error message stays in {@link #getLoadError()} to be shown to the user.
 * </p>
 */
public final class AppContext {

    /** Folder of the configuration files inside the resources. */
    public static final String JSON_FOLDER = "/json/";

    private static SimulationSystem system;
    private static String loadError;

    private AppContext() {
        // only static access: there is a single simulation
    }

    /**
     * Loads the simulation from the JSON files of the resources, only the first time.
     *
     * @return the shared simulation
     * @throws SGMMSException if a file is missing or its content is invalid (the message says which)
     */
    public static synchronized SimulationSystem load() {
        if (system == null) {
            try {
                system = SimulationSystem.fromFiles(resource("map.json"), resource("routes.json"),
                        resource("vehicles.json"));
                loadError = null;
            } catch (SGMMSException e) {
                loadError = e.getMessage();
                throw e;
            }
        }
        return system;
    }

    /** @return the shared simulation, or null if it has not been loaded (or could not be). */
    public static synchronized SimulationSystem get() {
        return system;
    }

    /**
     * Replaces the shared simulation, for example with one recovered from a saved file. Null clears it.
     */
    public static synchronized void set(SimulationSystem newSystem) {
        system = newSystem;
        loadError = null;
    }

    /**
     * Saves the shared simulation with Java serialization (RF-16): incidents, vehicles, clock and score.
     *
     * @return the path of the saved file
     * @throws exceptions.PersistenceException if there is no simulation or the file cannot be written
     */
    public static synchronized String save(String path) {
        if (system == null) {
            throw new exceptions.PersistenceException("No hay una simulación cargada para guardar.");
        }
        return new PersistenceManager().saveState(system.toState(), path);
    }

    /**
     * Continues a simulation saved with {@link #save}: the city (map, routes and graph) is read again from
     * the JSON files and the saved incidents, vehicles, clock and score are put back. The recovered
     * simulation replaces the shared one; if anything fails, the current one is kept.
     *
     * @return the recovered simulation
     * @throws SGMMSException if the file does not exist, is damaged or the configuration cannot be read
     */
    public static synchronized SimulationSystem loadSaved(String path) {
        SimulationState state = new PersistenceManager().loadState(path);
        SimulationSystem recovered = SimulationSystem.fromSaved(new ConfigLoader().loadAll(resource("map.json"),
                resource("routes.json"), resource("vehicles.json")), state);
        system = recovered;
        loadError = null;
        return recovered;
    }

    /** @return the message of the last failed load, or null. */
    public static synchronized String getLoadError() {
        return loadError;
    }

    /**
     * Path on disk of a configuration file. When the application runs from the folders of the project
     * the resource already is a file; inside a jar it is copied to a temporary file first, because the
     * {@code ConfigLoader} reads paths.
     */
    static String resource(String name) {
        URL url = AppContext.class.getResource(JSON_FOLDER + name);
        if (url == null) {
            throw new InvalidConfigurationException("No se encontró el archivo de configuración " + name
                    + " en los recursos (" + JSON_FOLDER + ").");
        }
        try {
            if ("file".equals(url.getProtocol())) {
                return new File(url.toURI()).getAbsolutePath();
            }
            Path copy = Files.createTempFile("sgmms-", "-" + name);
            copy.toFile().deleteOnExit();
            try (InputStream in = url.openStream()) {
                Files.copy(in, copy, StandardCopyOption.REPLACE_EXISTING);
            }
            return copy.toString();
        } catch (IOException | URISyntaxException e) {
            throw new InvalidConfigurationException("No se pudo leer el archivo de configuración " + name
                    + ": " + e.getMessage());
        }
    }
}
