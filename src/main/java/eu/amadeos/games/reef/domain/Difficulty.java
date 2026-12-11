package eu.amadeos.games.reef.domain;

import java.util.Locale;
import java.util.Optional;

/** How hard the game is: the pace of everything, the subs at the start, when the rays come. Each has its own best scores. */
public enum Difficulty {
    EASY(0.8, 4, 5, 1.4),
    NORMAL(1.0, 3, 3, 1.0),
    HARD(1.2, 3, 2, 0.75);

    /** Speeds are multiplied by this. */
    public final double pace;
    public final int lives;
    /** The first wave with rays. */
    public final int firstRayWave;
    /** Waits between creatures are multiplied by this. */
    public final double calm;

    Difficulty(double pace, int lives, int firstRayWave, double calm) {
        this.pace = pace;
        this.lives = lives;
        this.firstRayWave = firstRayWave;
        this.calm = calm;
    }

    /** The name in settings files and score tables. */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Optional<Difficulty> ofId(String id) {
        for (Difficulty d : values()) {
            if (d.id().equals(id)) return Optional.of(d);
        }
        return Optional.empty();
    }
}
