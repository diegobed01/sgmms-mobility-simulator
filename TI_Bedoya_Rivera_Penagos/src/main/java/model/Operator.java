package model;

public class Operator {
    private CityMap map;
    private Position position;
    private OperatorHistory history;
    private int score = 0;

    public Operator(Position position) {
        this.position = position;
    }
    public Operator(CityMap map, Position position, OperatorHistory history) {
        this.map = map;
        this.position = position;
        this.history = history;
    }

    public Position getPosition() { return position; }
    public int getScore() { return score; }
    public void setScore(int score) { this.score = score; }

    public Position moveOperator(Direction direction) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}