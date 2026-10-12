package model;

/** Result of the accident detection: where it happens, which criterion applied and a description. */
public class AccidentReport {

    private final Position position;
    private final AccidentCriterion criterion;
    private final String description;

    public AccidentReport(Position position, AccidentCriterion criterion, String description) {
        this.position = position;
        this.criterion = criterion;
        this.description = description;
    }

    public Position getPosition() {
        return position;
    }

    public AccidentCriterion getCriterion() {
        return criterion;
    }

    public String getDescription() {
        return description;
    }
}
