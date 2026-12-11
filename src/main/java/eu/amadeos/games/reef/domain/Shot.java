package eu.amadeos.games.reef.domain;

/** A shot of the sub: straight up, fast, until it hits something or leaves the field at the top. */
public final class Shot {
    private final double x;
    private double y;
    private double previousY;
    private boolean spent;

    Shot(double x, double y) {
        this.x = x;
        this.y = previousY = y;
    }

    void move(double seconds) {
        previousY = y;
        y -= Field.SHOT_SPEED * seconds;
    }

    void spend() {
        spent = true;
    }

    boolean gone() {
        return spent || y < -1;
    }

    public double x() {
        return x;
    }

    public double y() {
        return y;
    }

    public double previousY() {
        return previousY;
    }
}
