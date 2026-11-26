package controller;

import javafx.application.Platform;

/**
 * {@link UiExecutor} for the real application: it posts the task to the JavaFX Application Thread
 * with {@code Platform.runLater}. It lives in the controller layer on purpose: the model never
 * imports JavaFX (MVC).
 */
public class FxUiExecutor implements UiExecutor {

    /**
     * Time: O(1). Space: O(1).
     *
     * @throws NullPointerException if the task is null (the check of {@code Platform.runLater})
     */
    @Override
    public void runOnUi(Runnable task) {
        Platform.runLater(task);
    }
}
