package eu.amadeos.games.reef.domain;

/**
 * The field and the numbers of the game. The rules count in cells: the centre of the cell in column 3,
 * row 5 is (3, 5), as for the engine's walkers and chains. Speeds are cells per second.
 */
public final class Field {
    // --8<-- [start:field]
    /** The reef: 28 columns and 31 rows of cells, 12 logical units each, below a band of 28 for the score. */
    public static final int COLUMNS = 28;
    public static final int ROWS = 31;
    public static final double CELL = 12;
    public static final double TOP = 28;
    public static final double WIDTH = COLUMNS * CELL;
    public static final double HEIGHT = TOP + ROWS * CELL;
    /** The sea floor: the lowest six rows, where the sub moves. */
    public static final int FLOOR_ROWS = 6;
    public static final int FLOOR_TOP = ROWS - FLOOR_ROWS;
    // --8<-- [end:field]

    // --8<-- [start:numbers]
    public static final double SUB_SPEED = 13;
    /** Half the sub's size: it touches a coral or a segment within this distance of its centre. */
    public static final double SUB_RADIUS = 0.42;
    /** How close the sub's centre comes to the left and right edges: the whole sub stays in sight. */
    public static final double SUB_MARGIN = 0.4;
    public static final double SHOT_SPEED = 48;
    /** A segment, a creature: hit by a shot within this distance of its centre. */
    public static final double SEGMENT_RADIUS = 0.55;
    /** The serpent in the first wave, cells per second; later waves and harder games are faster. */
    public static final double SERPENT_SPEED = 8;
    public static final int SERPENT_LENGTH = 12;
    /** Hits a coral takes. */
    public static final int CORAL_STRENGTH = 4;
    /** Corals at the start of a game, above the sea floor, and on it. */
    public static final int START_CORALS = 38;
    public static final int START_FLOOR_CORALS = 4;
    // --8<-- [end:numbers]

    public static final double CRAB_SPEED_X = 5;
    public static final double CRAB_SPEED_Y = 8;
    public static final double JELLY_SPEED = 9;
    /** The chance that a sinking jellyfish leaves a coral in a row it passes. */
    public static final double JELLY_DROPS = 0.2;
    /** Fewer corals than this on the sea floor, and a jellyfish may come to drop new ones. */
    public static final int JELLY_WHEN_FLOOR_CORALS_BELOW = 5;
    public static final double RAY_SPEED = 6;
    /** The highest and lowest rows a ray glides along. */
    public static final int RAY_TOP = 3;
    public static final int RAY_BOTTOM = FLOOR_TOP - 6;
    /** A pearl clam lies on the sea floor this long; shot, it gives a double shot for {@link #DOUBLE_SHOT}. */
    public static final double CLAM_SECONDS = 8;
    public static final double DOUBLE_SHOT = 10;

    // --8<-- [start:points]
    public static final int SEGMENT_POINTS = 20;
    public static final int HEAD_POINTS = 150;
    public static final int CORAL_POINTS = 2;
    public static final int HEAL_POINTS = 5;
    public static final int JELLY_POINTS = 300;
    public static final int RAY_POINTS = 800;
    public static final int CLAM_POINTS = 100;
    /** The crab is worth more the closer it is to the sub. */
    public static final int[] CRAB_POINTS = {750, 500, 250};
    public static final int EXTRA_SUB_EVERY = 15_000;
    public static final int MAX_LIVES = 6;
    // --8<-- [end:points]

    /** A wave's number on the screen before the serpent comes. */
    public static final double WAVE_INTRO = 1.6;
    /** After a lost sub, before the reef heals and the next sub comes. */
    public static final double RESPAWN_SECONDS = 2.2;
    /** Once a serpent's head is on the sea floor, a new head swims in from a side this often. */
    public static final double REINFORCE_SECONDS = 6;
    public static final int MAX_SERPENTS = 12;

    private Field() {
    }

    /** Logical x of the centre of column {@code col} (any fraction). */
    public static double x(double col) {
        return (col + 0.5) * CELL;
    }

    /** Logical y of the centre of row {@code row}. */
    public static double y(double row) {
        return TOP + (row + 0.5) * CELL;
    }

    public static boolean inside(int col, int row) {
        return col >= 0 && col < COLUMNS && row >= 0 && row < ROWS;
    }

    /** Waves get faster: 4 % a wave, at most 40 % more. */
    public static double pace(int wave) {
        return 1 + Math.min(wave - 1, 10) * 0.04;
    }

    /** Single heads besides the serpent: none in the first wave, one more each wave, at most seven. */
    public static int extraHeads(int wave) {
        return Math.min(wave - 1, 7);
    }
}
