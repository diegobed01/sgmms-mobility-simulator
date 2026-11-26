package controller;

/**
 * Way of running a task on the thread that draws the interface (the JavaFX Application Thread).
 * <p>
 * The simulation threads never touch the view: they hand the update to a {@code UiExecutor}. In the
 * real application the implementation is {@link FxUiExecutor} ({@code Platform.runLater}); in the
 * tests it is a fake one, so the controller logic can be checked without opening a window.
 * </p>
 */
@FunctionalInterface
public interface UiExecutor {

    /**
     * Schedules the task to run later on the interface thread. It must not block the caller.
     * Time: O(1). Space: O(1).
     */
    void runOnUi(Runnable task);
}
