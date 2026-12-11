package eu.amadeos.games.reef.domain;

/**
 * The player's diving sub. It moves freely on the sea floor, the lowest rows, but not through corals: each
 * axis of a step is taken on its own, so it slides along a coral it touches instead of sticking to it.
 */
public final class Sub {
    private double x;
    private double y;
    private double previousX;
    private double previousY;

    Sub(double x, double y) {
        this.x = previousX = x;
        this.y = previousY = y;
    }

    // --8<-- [start:move]
    void move(Steering steering, double seconds, Reef reef) {
        previousX = x;
        previousY = y;
        double step = Field.SUB_SPEED * seconds;
        double dx;
        double dy;
        if (steering.aims()) {
            dx = Math.clamp(steering.targetX() - x, -step, step);
            dy = Math.clamp(steering.targetY() - y, -step, step);
        } else {
            dx = steering.moveX() * step;
            dy = steering.moveY() * step;
        }
        double nx = Math.clamp(x + dx, Field.SUB_MARGIN, Field.COLUMNS - 1 - Field.SUB_MARGIN);
        if (free(nx, y, reef)) x = nx;
        double ny = Math.clamp(y + dy, Field.FLOOR_TOP, Field.ROWS - 1);
        if (free(x, ny, reef)) y = ny;
    }

    /** No coral within the sub's size around {@code x}, {@code y}. */
    static boolean free(double x, double y, Reef reef) {
        double r = Field.SUB_RADIUS;
        for (double cx : new double[]{x - r, x + r}) {
            for (double cy : new double[]{y - r, y + r}) {
                if (reef.has((int) Math.round(cx), (int) Math.round(cy))) return false;
            }
        }
        return true;
    }
    // --8<-- [end:move]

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

    /** Where shots leave: the top of the nozzle. */
    double nozzleY() {
        return y - 0.6;
    }
}
