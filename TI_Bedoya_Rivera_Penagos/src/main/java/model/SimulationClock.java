package model;

/** Simulation clock in whole seconds. It starts at 0 s. */
public class SimulationClock {

    private int seconds;

    public int getSeconds() {
        return seconds;
    }

    /** @throws IllegalArgumentException if the value is negative */
    public void setSeconds(int seconds) {
        if (seconds < 0) {
            throw new IllegalArgumentException("El reloj de simulación no puede ser negativo: " + seconds);
        }
        this.seconds = seconds;
    }

    public void advance(int delta) {
        setSeconds(seconds + delta);
    }
}
