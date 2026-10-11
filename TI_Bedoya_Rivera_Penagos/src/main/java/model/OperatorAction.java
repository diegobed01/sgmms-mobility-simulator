package model;

import java.time.LocalDateTime;

public class OperatorAction {
    private final ActionType type;
    private final String description;
    private LocalDateTime dateTime;

    public OperatorAction(ActionType type, String description) {
        this.type = type;
        this.description = description;
    }

    public ActionType getType() { return type; }
    public String getDescription() { return description; }
    public LocalDateTime getDateTime() { return dateTime; }
    public void setDateTime(LocalDateTime dateTime) { this.dateTime = dateTime; }
}