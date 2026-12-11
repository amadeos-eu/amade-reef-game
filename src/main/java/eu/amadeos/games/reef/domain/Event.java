package eu.amadeos.games.reef.domain;

/** Something that happened in a step; the user interface decides what it looks and sounds like. */
// --8<-- [start:event]
public sealed interface Event {
    record Fired(double x, double y) implements Event {
    }

    /** A segment was shot; it became a coral (unless it was outside the field). */
    record SegmentHit(double x, double y, boolean head, int points) implements Event {
    }

    record CoralHit(int col, int row, boolean destroyed) implements Event {
    }

    record CreatureHit(Creature.Kind kind, double x, double y, int points, boolean gone) implements Event {
    }

    record CreatureCame(Creature.Kind kind) implements Event {
    }

    record ClamShot(double x, double y, int points) implements Event {
    }

    /** A ray made a coral sting. */
    record Stung(int col, int row) implements Event {
    }

    record SubLost(double x, double y) implements Event {
    }

    /** After a lost sub, the damaged corals grew back, each for a few points. */
    record Healed(int corals, int points) implements Event {
    }

    record SubReady(double x, double y) implements Event {
    }

    record WaveStarted(int wave) implements Event {
    }

    record WaveCleared(int wave) implements Event {
    }

    record ExtraSub(int lives) implements Event {
    }

    record GameOver(GameResult result) implements Event {
    }
}
// --8<-- [end:event]
