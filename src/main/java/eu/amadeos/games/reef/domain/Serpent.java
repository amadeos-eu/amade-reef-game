package eu.amadeos.games.reef.domain;

import eu.amadeos.gameengine.tile.Cell;
import eu.amadeos.gameengine.tile.Chain;
import eu.amadeos.gameengine.tile.Direction;
import eu.amadeos.gameengine.tile.Walker;

/**
 * A sea serpent: a chain of segments and the way it winds. It swims along its row until a coral or the
 * edge is in the way; then it moves one row down (or up) and turns. On the lowest row it turns upwards and
 * winds back up to the top of the sea floor, and down again. Touching a stinging anemone makes it dive
 * straight to the bottom.
 */
public final class Serpent implements Walker.Steering {
    private final Reef reef;
    private Chain chain;
    /** Along the row: +1 to the right, -1 to the left. */
    private int across;
    /** Between the rows: +1 down, -1 up. */
    private int down = 1;
    private boolean diving;

    Serpent(Chain chain, int across, Reef reef) {
        this.chain = chain;
        this.across = across;
        this.reef = reef;
    }

    /** A serpent of {@code length} coming in at the top of column {@code col}, its body still above the field. */
    static Serpent entering(int col, int length, int across, Reef reef) {
        return new Serpent(Chain.line(new Cell(col, 0), Direction.UP, length), across, reef);
    }

    // --8<-- [start:steer]
    @Override
    public Direction choose(int col, int row, Direction heading) {
        if (row < 0) return Direction.DOWN;                 // still coming in from above
        if (diving) {
            if (row < Field.ROWS - 1) return Direction.DOWN;
            diving = false;
            down = -1;
        }
        int next = col + across;
        boolean inside = next >= 0 && next < Field.COLUMNS;
        if (inside && reef.stinging(next, row) && row < Field.ROWS - 1 && heading != Direction.UP) {
            diving = true;
            return Direction.DOWN;
        }
        if ((inside || outsideAndComingIn(col)) && !reef.has(next, row)) {
            return across > 0 ? Direction.RIGHT : Direction.LEFT;
        }
        // Blocked: one row down (or up), and back the other way.
        if (down > 0 && row >= Field.ROWS - 1) down = -1;
        else if (down < 0 && row <= Field.FLOOR_TOP) down = 1;
        across = -across;
        Direction vertical = down > 0 ? Direction.DOWN : Direction.UP;
        if (heading != null && vertical == heading.opposite()) {
            // Straight back into its own neck: along the row instead, the new way.
            return across > 0 ? Direction.RIGHT : Direction.LEFT;
        }
        return vertical;
    }
    // --8<-- [end:steer]

    /** A head that swims in from beside the field heads into it. */
    private boolean outsideAndComingIn(int col) {
        return (col < 0 && across > 0) || (col >= Field.COLUMNS && across < 0);
    }

    void swim(double distance) {
        chain.advance(distance, this);
    }

    // --8<-- [start:split]
    /**
     * Segment {@code index} was shot: this serpent keeps the segments in front of it (none if the head was
     * hit); the ones behind become a serpent of its own, returned, or {@code null} if there are none.
     */
    Serpent splitAt(int index) {
        Chain.Parts parts = chain.split(index);
        Serpent back = parts.back() == null ? null : new Serpent(parts.back(), across, reef);
        if (back != null) {
            back.down = down;
            back.diving = diving;
        }
        chain = parts.front();
        return back;
    }
    // --8<-- [end:split]

    /** False once its last segment was shot. */
    boolean alive() {
        return chain != null;
    }

    public Chain chain() {
        return chain;
    }

    /** +1 swimming right, -1 left: the way its head looks. */
    public int across() {
        return across;
    }

    public boolean diving() {
        return diving;
    }

    /** True once its head is on the sea floor. */
    boolean onFloor() {
        return chain.head().row() >= Field.FLOOR_TOP;
    }
}
