package eu.amadeos.games.reef.domain;

/**
 * Something that swims through the reef besides the serpent: the crab on the sea floor, the jellyfish
 * sinking from the top, the ray gliding across. One class for all three: a kind, a position and a speed;
 * what each does with them is the game's business.
 */
public final class Creature {
    public enum Kind { CRAB, JELLY, RAY }

    private final Kind kind;
    private double x;
    private double y;
    private double previousX;
    private double previousY;
    private double vx;
    private double vy;
    private int hits;
    private double age;

    Creature(Kind kind, double x, double y, double vx, double vy) {
        this.kind = kind;
        this.x = previousX = x;
        this.y = previousY = y;
        this.vx = vx;
        this.vy = vy;
    }

    void move(double seconds) {
        previousX = x;
        previousY = y;
        x += vx * seconds;
        y += vy * seconds;
        age += seconds;
    }

    void bounceY() {
        vy = -vy;
    }

    void speedUp(double factor) {
        vx *= factor;
        vy *= factor;
    }

    /** One more hit; how many it has taken. */
    int hit() {
        return ++hits;
    }

    public Kind kind() {
        return kind;
    }

    public double x() {
        return x;
    }

    public double y() {
        return y;
    }

    public double previousX() {
        return previousX;
    }

    public double previousY() {
        return previousY;
    }

    public double vx() {
        return vx;
    }

    public double vy() {
        return vy;
    }

    public int hits() {
        return hits;
    }

    /** Seconds since it appeared, for its animation. */
    public double age() {
        return age;
    }

    /** Out of the field on the side it is heading for. */
    boolean left() {
        return x < -2 || x > Field.COLUMNS + 1 || y > Field.ROWS + 1;
    }
}
