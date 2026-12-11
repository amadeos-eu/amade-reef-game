package eu.amadeos.games.reef.domain;

/**
 * What the player wants in one step: a direction from the keys ({@code -1}, 0 or 1 on each axis), or a
 * point the sub heads for (the mouse, in cells; {@code NaN} when the keys steer), and whether to fire.
 */
public record Steering(int moveX, int moveY, double targetX, double targetY, boolean fire) {
    public static final Steering NONE = new Steering(0, 0, Double.NaN, Double.NaN, false);

    public static Steering keys(int moveX, int moveY, boolean fire) {
        return new Steering(moveX, moveY, Double.NaN, Double.NaN, fire);
    }

    public boolean aims() {
        return !Double.isNaN(targetX);
    }
}
