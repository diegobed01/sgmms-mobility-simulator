package view.sprites;

import javafx.scene.image.Image;
import model.structures.HashTable;

import java.net.URL;

/**
 * Loads the sprite images from the resources folder /sprites and keeps them in the project's own
 * {@link HashTable}, so each PNG is read only once however many cells use it. There is a single shared
 * instance (Singleton) because the images are the same for every screen.
 * <p>
 * A missing or broken image is not an error that closes the application: {@link #getImage} returns null
 * and the sprite draws its fallback shape.
 * </p>
 */
public final class SpriteSheet {

    /** Folder of the images inside the resources. */
    public static final String FOLDER = "/sprites/";

    private static SpriteSheet instance;

    private final HashTable<String, Image> cache = new HashTable<>();
    private final HashTable<String, Boolean> missing = new HashTable<>();

    private SpriteSheet() {
    }

    /** @return the shared sheet. Time O(1). */
    public static synchronized SpriteSheet getInstance() {
        if (instance == null) {
            instance = new SpriteSheet();
        }
        return instance;
    }

    /**
     * Path of an image inside the resources, e.g. "ambulance" → "/sprites/ambulance.png".
     *
     * @throws IllegalArgumentException if the name is null or blank
     */
    public static String resourcePath(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre del sprite no puede estar vacío.");
        }
        return FOLDER + name.trim() + ".png";
    }

    /** @return true if the PNG of the sprite is in the resources. It does not need JavaFX. Time O(1). */
    public static boolean exists(String name) {
        return SpriteSheet.class.getResource(resourcePath(name)) != null;
    }

    /**
     * Image of a sprite, loaded the first time and taken from the cache afterwards.
     * <p>Time: O(1) average (hash table); the first load reads the file. Space: one image per name.</p>
     *
     * @return the image, or null if it does not exist or cannot be read
     */
    public synchronized Image getImage(String name) {
        if (name == null || name.trim().isEmpty()) {
            return null;
        }
        Image image = cache.get(name);
        if (image != null || missing.containsKey(name)) {
            return image;
        }
        URL url = SpriteSheet.class.getResource(resourcePath(name));
        if (url != null) {
            Image loaded = new Image(url.toExternalForm());
            if (!loaded.isError()) {
                cache.put(name, loaded);
                return loaded;
            }
        }
        missing.put(name, Boolean.TRUE);
        return null;
    }
}
