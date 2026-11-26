package controller;

import exceptions.InvalidIndicatorDataException;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.util.Duration;
import model.IncidentActivitySimulator;
import model.IncidentManager;
import model.IncidentStatistics;
import model.IncidentType;
import model.Severity;
import model.StatisticsCalculator;
import view.StatisticsFormatter;

import java.util.Random;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Controller of the "Estadísticas" screen (APO II, Entrega 3).
 * <p>
 * MVC: the model is {@link IncidentManager} + {@link StatisticsCalculator}; the view is the FXML (labels,
 * a bar chart of active/resolved incidents per type and a pie chart per severity) and
 * {@link StatisticsFormatter}; this class only connects them.
 * </p>
 * <p>
 * Concurrency: two threads share the IncidentManager. The "actividad" thread (a single-thread scheduled
 * executor) generates and resolves incidents; the JavaFX thread reads a copy every second with a
 * {@link Timeline}. The copy is taken in a {@code synchronized} method of the model, so the screen never
 * sees a half-updated tree or hash table. Errors in the background thread are sent to the screen with
 * {@code Platform.runLater} and do not close the application.
 * </p>
 */
public class StatisticsController {

    private static final Duration REFRESH_EVERY = Duration.seconds(1);
    private static final long ACTIVITY_PERIOD_MS = 800;
    private static final int DEMO_MAP_WIDTH = 10;
    private static final int DEMO_MAP_HEIGHT = 8;

    @FXML
    private Label totalLabel;
    @FXML
    private Label activeLabel;
    @FXML
    private Label resolvedLabel;
    @FXML
    private Label rateLabel;
    @FXML
    private Label averageLabel;
    @FXML
    private Label averageByTypeLabel;
    @FXML
    private Label messageLabel;
    @FXML
    private Button activityButton;
    @FXML
    private BarChart<String, Number> typeChart;
    @FXML
    private PieChart severityChart;

    private final StatisticsCalculator calculator = new StatisticsCalculator();
    private final XYChart.Series<String, Number> activeSeries = new XYChart.Series<>();
    private final XYChart.Series<String, Number> resolvedSeries = new XYChart.Series<>();
    private IncidentManager incidents = new IncidentManager(null, null, id -> id != null && id.startsWith("V-"));
    private Timeline autoRefresh;
    private ScheduledExecutorService activity;

    @FXML
    private void initialize() {
        activeSeries.setName("Activos");
        resolvedSeries.setName("Resueltos");
        for (IncidentType type : IncidentType.values()) {
            activeSeries.getData().add(new XYChart.Data<>(StatisticsFormatter.label(type), 0));
            resolvedSeries.getData().add(new XYChart.Data<>(StatisticsFormatter.label(type), 0));
        }
        typeChart.getData().add(activeSeries);
        typeChart.getData().add(resolvedSeries);
        typeChart.setAnimated(false);
        for (Severity severity : Severity.values()) {
            severityChart.getData().add(new PieChart.Data(StatisticsFormatter.label(severity), 0));
        }
        severityChart.setAnimated(false);

        autoRefresh = new Timeline(new KeyFrame(REFRESH_EVERY, event -> refresh()));
        autoRefresh.setCycleCount(Animation.INDEFINITE);
        autoRefresh.play();
        refresh();
    }

    /**
     * Uses the IncidentManager of the running simulation instead of the one of this screen. The
     * simulated activity is stopped, because the real simulation already generates incidents.
     */
    public void setIncidentManager(IncidentManager incidents) {
        if (incidents != null) {
            stopActivity();
            this.incidents = incidents;
            activityButton.setDisable(true);
            refresh();
        }
    }

    /** Stops the timer and the background thread; the window calls it when it closes. */
    public void stop() {
        if (autoRefresh != null) {
            autoRefresh.stop();
        }
        stopActivity();
    }

    @FXML
    private void onToggleActivity() {
        if (activity == null) {
            startActivity();
        } else {
            stopActivity();
        }
    }

    @FXML
    private void onRefresh() {
        refresh();
    }

    private void startActivity() {
        IncidentActivitySimulator simulator = new IncidentActivitySimulator(incidents, new Random(),
                DEMO_MAP_WIDTH, DEMO_MAP_HEIGHT);
        activity = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "estadisticas-actividad");
            thread.setDaemon(true); // it never keeps the application open
            return thread;
        });
        activity.scheduleAtFixedRate(() -> {
            try {
                simulator.step();
            } catch (RuntimeException e) {
                Platform.runLater(() -> messageLabel.setText("Error en la actividad simulada: " + e.getMessage()));
            }
        }, 0, ACTIVITY_PERIOD_MS, TimeUnit.MILLISECONDS);
        activityButton.setText("Detener actividad");
        messageLabel.setText("Generando y resolviendo incidentes en un hilo aparte...");
    }

    private void stopActivity() {
        if (activity != null) {
            activity.shutdownNow();
            activity = null;
        }
        if (activityButton != null) {
            activityButton.setText("Simular actividad");
        }
    }

    /** Runs on the JavaFX thread: asks the model for a copy, computes the statistics and repaints. */
    private void refresh() {
        IncidentStatistics stats;
        try {
            stats = calculator.calculate(incidents.getAllIncidents());
        } catch (InvalidIndicatorDataException e) {
            messageLabel.setText("No se pudieron calcular las estadísticas: " + e.getMessage());
            return;
        }
        totalLabel.setText(String.valueOf(stats.getTotal()));
        activeLabel.setText(stats.getActive() + "  (pendientes " + stats.getPending()
                + ", en proceso " + stats.getInProgress() + ")");
        resolvedLabel.setText(String.valueOf(stats.getResolved()));
        rateLabel.setText(StatisticsFormatter.percent(stats.getResolutionRate()));
        averageLabel.setText(StatisticsFormatter.duration(stats.getAverageResolutionSeconds()));

        StringBuilder byType = new StringBuilder();
        IncidentType[] types = IncidentType.values();
        for (int i = 0; i < types.length; i++) {
            IncidentType type = types[i];
            activeSeries.getData().get(i).setYValue(stats.getActive(type));
            resolvedSeries.getData().get(i).setYValue(stats.getResolved(type));
            if (i > 0) {
                byType.append("   |   ");
            }
            byType.append(StatisticsFormatter.label(type)).append(": ")
                    .append(StatisticsFormatter.duration(stats.getAverageResolutionSeconds(type)));
        }
        averageByTypeLabel.setText(byType.toString());

        Severity[] severities = Severity.values();
        for (int i = 0; i < severities.length; i++) {
            severityChart.getData().get(i).setPieValue(stats.getCount(severities[i]));
        }
    }
}
