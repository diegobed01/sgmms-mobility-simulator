package model;

public class Operator {
    private Position position;
    private int score = 0;

    public Operator(Position position) {
        this.position = position;
    }

    public Position getPosition() { return position; }
    public int getScore() { return score; }
    public void setScore(int score) { this.score = score; }
}