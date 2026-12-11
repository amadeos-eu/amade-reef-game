package eu.amadeos.games.reef.domain;

import java.util.random.RandomGenerator;

/**
 * The corals, one per cell at most: how many hits each can still take, and whether a ray made it a
 * stinging anemone. A plain grid of numbers; the serpent's steering asks it where it may swim.
 */
public final class Reef {
    private final int[][] strength = new int[Field.COLUMNS][Field.ROWS];
    private final boolean[][] stinging = new boolean[Field.COLUMNS][Field.ROWS];

    /** A reef of {@code corals} above the sea floor and {@code floorCorals} on it, never in the top row. */
    public static Reef scattered(RandomGenerator random, int corals, int floorCorals) {
        Reef reef = new Reef();
        reef.scatter(random, corals, 1, Field.FLOOR_TOP - 1);
        reef.scatter(random, floorCorals, Field.FLOOR_TOP, Field.ROWS - 2);
        return reef;
    }

    private void scatter(RandomGenerator random, int count, int fromRow, int toRow) {
        int placed = 0;
        for (int tries = 0; placed < count && tries < count * 20; tries++) {
            int col = random.nextInt(Field.COLUMNS);
            int row = fromRow + random.nextInt(toRow - fromRow + 1);
            if (has(col, row)) continue;
            grow(col, row);
            placed++;
        }
    }

    public boolean has(int col, int row) {
        return Field.inside(col, row) && strength[col][row] > 0;
    }

    /** Hits it can still take, 0 where there is none. */
    public int strength(int col, int row) {
        return Field.inside(col, row) ? strength[col][row] : 0;
    }

    public boolean stinging(int col, int row) {
        return has(col, row) && stinging[col][row];
    }

    /** A new coral at full strength; false if the cell is outside or taken. */
    public boolean grow(int col, int row) {
        if (!Field.inside(col, row) || strength[col][row] > 0) return false;
        strength[col][row] = Field.CORAL_STRENGTH;
        stinging[col][row] = false;
        return true;
    }

    /** One hit; true if that was the last and the coral is gone. */
    public boolean hit(int col, int row) {
        if (!has(col, row)) return false;
        strength[col][row]--;
        if (strength[col][row] > 0) return false;
        stinging[col][row] = false;
        return true;
    }

    /** Gone at once, e.g. eaten by the crab; false if there was none. */
    public boolean remove(int col, int row) {
        if (!has(col, row)) return false;
        strength[col][row] = 0;
        stinging[col][row] = false;
        return true;
    }

    /** A ray touched it; true if it was a coral and did not sting yet. */
    public boolean sting(int col, int row) {
        if (!has(col, row) || stinging[col][row]) return false;
        stinging[col][row] = true;
        return true;
    }

    /**
     * After a lost sub: every damaged coral grows back to full strength and every anemone becomes a coral
     * again. Returns how many were healed.
     */
    public int heal() {
        int healed = 0;
        for (int c = 0; c < Field.COLUMNS; c++) {
            for (int r = 0; r < Field.ROWS; r++) {
                if (strength[c][r] == 0) continue;
                if (strength[c][r] < Field.CORAL_STRENGTH || stinging[c][r]) {
                    strength[c][r] = Field.CORAL_STRENGTH;
                    stinging[c][r] = false;
                    healed++;
                }
            }
        }
        return healed;
    }

    /** Corals on the sea floor, where the sub moves. */
    public int onFloor() {
        int count = 0;
        for (int c = 0; c < Field.COLUMNS; c++) {
            for (int r = Field.FLOOR_TOP; r < Field.ROWS; r++) {
                if (strength[c][r] > 0) count++;
            }
        }
        return count;
    }

    public int count() {
        int count = 0;
        for (int c = 0; c < Field.COLUMNS; c++) {
            for (int r = 0; r < Field.ROWS; r++) {
                if (strength[c][r] > 0) count++;
            }
        }
        return count;
    }
}
