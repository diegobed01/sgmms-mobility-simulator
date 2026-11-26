package model;

import exceptions.PersistenceException;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InvalidClassException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.ObjectStreamException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

/**
 * Saves and restores the state of the simulation with Java serialization (RF-16).
 * <ul>
 *   <li>Saving writes first to a temporary file and then replaces the real one, so a failure in the
 *   middle never leaves a broken save file and never changes the state in memory.</li>
 *   <li>Loading checks that the file exists and really contains a {@link SimulationState}; a corrupt
 *   file or one with another object is rejected with a clear message.</li>
 * </ul>
 * Every problem is reported with {@link PersistenceException} (a checked SGMMSException), so the screen
 * that calls it is forced to show the message instead of closing.
 */
public class PersistenceManager {

    private static final String TEMP_SUFFIX = ".tmp";

    public PersistenceManager() {
    }

    /**
     * Serializes the state into the file.
     * <p>Time: O(i + v) for i incidents and v vehicles. Space: O(i + v) in the stream buffer.</p>
     *
     * @return a confirmation message for the operator
     * @throws PersistenceException if the state or the path are missing, the folder does not exist or the
     *                              file cannot be written; in that case no file is left behind
     */
    public String saveState(SimulationState state, String path) throws PersistenceException {
        if (state == null) {
            throw new PersistenceException("No hay un estado de simulación para guardar.");
        }
        File target = requireFile(path);
        File folder = target.getAbsoluteFile().getParentFile();
        if (folder == null || !folder.isDirectory()) {
            throw new PersistenceException("No se pudo guardar: la carpeta " + folder + " no existe.");
        }
        File temp = new File(folder, target.getName() + TEMP_SUFFIX);
        try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(temp))) {
            out.writeObject(state);
        } catch (IOException e) {
            deleteQuietly(temp);
            throw new PersistenceException("No se pudo guardar la simulación en " + target.getName()
                    + ": " + e.getMessage());
        }
        try {
            Files.move(temp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            deleteQuietly(temp);
            throw new PersistenceException("No se pudo reemplazar el archivo " + target.getName()
                    + ": " + e.getMessage());
        }
        return "Simulación guardada en " + target.getName() + " (" + state.getActiveIncidents().size()
                + " incidentes activos, " + state.getVehicles().size() + " vehículos, ciclo " + state.getCycle() + ").";
    }

    /**
     * Restores a state saved with {@link #saveState}.
     * <p>Time: O(i + v). Space: O(i + v).</p>
     *
     * @throws PersistenceException if the file does not exist, is corrupt, contains another kind of
     *                              object, or was saved by an incompatible version of the classes
     */
    public SimulationState loadState(String path) throws PersistenceException {
        File source = requireFile(path);
        if (!source.isFile()) {
            throw new PersistenceException("No existe el archivo de guardado " + source.getName() + ".");
        }
        Object read;
        // Both streams are resources: if the header is corrupt the ObjectInputStream constructor fails,
        // and the FileInputStream must still be closed (on Windows an open file cannot be deleted).
        try (FileInputStream file = new FileInputStream(source);
             ObjectInputStream in = new ObjectInputStream(file)) {
            read = in.readObject();
        } catch (InvalidClassException e) {
            throw new PersistenceException("El archivo " + source.getName()
                    + " fue guardado con una versión distinta del programa.");
        } catch (ObjectStreamException e) {
            throw new PersistenceException("El archivo " + source.getName() + " está dañado o no es un guardado del SGMMS.");
        } catch (IOException | ClassNotFoundException e) {
            throw new PersistenceException("No se pudo leer el archivo " + source.getName() + ": " + e.getMessage());
        }
        if (!(read instanceof SimulationState)) {
            throw new PersistenceException("El archivo " + source.getName() + " no contiene una simulación guardada.");
        }
        SimulationState state = (SimulationState) read;
        if (state.getActiveIncidents() == null || state.getVehicles() == null) {
            throw new PersistenceException("El archivo " + source.getName() + " tiene una simulación incompleta.");
        }
        return state;
    }

    private static File requireFile(String path) throws PersistenceException {
        if (path == null || path.trim().isEmpty()) {
            throw new PersistenceException("La ruta del archivo de guardado no puede estar vacía.");
        }
        return new File(path.trim());
    }

    private static void deleteQuietly(File file) {
        if (file.exists() && !file.delete()) {
            file.deleteOnExit();
        }
    }
}
