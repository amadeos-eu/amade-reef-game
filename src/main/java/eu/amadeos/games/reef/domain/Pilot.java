package eu.amadeos.games.reef.domain;

/**
 * The computer's player for the title screen: it stays near the bottom, slides under the lowest segment
 * and fires all the time, and keeps away from the crab.
 */
public final class Pilot {
    public Steering steer(Game game) {
        Sub sub = game.sub();
        if (sub == null) return Steering.NONE;
        double targetX = sub.x();
        double lowest = -99;
        for (Serpent serpent : game.serpents()) {
            for (int i = 0; i < serpent.chain().length(); i++) {
                double y = serpent.chain().y(i);
                if (y > lowest) {
                    lowest = y;
                    targetX = serpent.chain().x(i);
                }
            }
        }
        double targetY = Field.ROWS - 1;
        for (Creature c : game.creatures()) {
            if (c.kind() == Creature.Kind.CRAB && Math.abs(c.x() - sub.x()) < 4) {
                targetX = sub.x() + (c.x() < sub.x() ? 4 : -4);
            }
        }
        // A segment close above: step aside rather than wait for it.
        if (lowest > sub.y() - 2.5) targetX = sub.x() + (targetX < sub.x() ? 3 : -3);
        return new Steering(0, 0, Math.clamp(targetX, 0, Field.COLUMNS - 1), targetY, true);
    }
}
