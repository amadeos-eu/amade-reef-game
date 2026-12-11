package eu.amadeos.games.reef.domain;

import eu.amadeos.gameengine.tile.Cell;
import eu.amadeos.gameengine.tile.Chain;
import eu.amadeos.gameengine.tile.Direction;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SerpentTest {
    private final Reef reef = new Reef();

    /** A serpent on row {@code row}, head at {@code col}, body trailing behind it. */
    private Serpent at(int col, int row, int across, int length) {
        return new Serpent(Chain.line(new Cell(col, row), across > 0 ? Direction.LEFT : Direction.RIGHT, length),
                across, reef);
    }

    // --8<-- [start:test-turn]
    @Test
    void aCoralSendsItOneRowDownAndBack() {
        reef.grow(8, 4);
        Serpent serpent = at(5, 4, 1, 3);
        serpent.swim(2);                                    // to column 7, next to the coral
        assertEquals(new Cell(7, 4), serpent.chain().head());
        serpent.swim(1);
        assertEquals(new Cell(7, 5), serpent.chain().head(), "down, not through the coral");
        assertEquals(-1, serpent.across());
        serpent.swim(1);
        assertEquals(new Cell(6, 5), serpent.chain().head(), "and back the other way");
    }
    // --8<-- [end:test-turn]

    @Test
    void theEdgeTurnsItToo() {
        Serpent serpent = at(Field.COLUMNS - 1, 2, 1, 2);
        serpent.swim(1);
        assertEquals(new Cell(Field.COLUMNS - 1, 3), serpent.chain().head());
        assertEquals(-1, serpent.across());
    }

    @Test
    void itComesInFromAboveAndThenSwimsAlongTheTopRow() {
        Serpent serpent = Serpent.entering(10, 4, 1, reef);
        assertEquals(new Cell(10, -3), serpent.chain().cell(3), "the body still above the field");
        serpent.swim(3);
        assertEquals(new Cell(13, 0), serpent.chain().head());
        assertEquals(List.of(new Cell(13, 0), new Cell(12, 0), new Cell(11, 0), new Cell(10, 0)),
                serpent.chain().cells(), "the body has followed it down into the row");
    }

    @Test
    void onTheLowestRowItTurnsUpAndStaysOnTheSeaFloor() {
        Serpent serpent = at(1, Field.ROWS - 1, -1, 2);
        List<Integer> rows = new ArrayList<>();
        for (int i = 0; i < 400; i++) {
            serpent.swim(1);
            rows.add(serpent.chain().head().row());
        }
        assertEquals(Field.FLOOR_TOP, rows.stream().mapToInt(Integer::intValue).min().orElseThrow(),
                "it winds up to the top of the sea floor");
        assertEquals(Field.ROWS - 1, rows.stream().mapToInt(Integer::intValue).max().orElseThrow());
    }

    // --8<-- [start:test-dive]
    @Test
    void aStingingAnemoneMakesItDiveToTheBottom() {
        reef.grow(6, 3);
        reef.sting(6, 3);
        Serpent serpent = at(5, 3, 1, 3);
        serpent.swim(1);
        assertTrue(serpent.diving());
        serpent.swim(Field.ROWS - 5);
        assertEquals(new Cell(5, Field.ROWS - 1), serpent.chain().head(), "straight down, past every coral");
        serpent.swim(1);
        assertFalse(serpent.diving());
    }
    // --8<-- [end:test-dive]

    @Test
    void aHitInTheMiddleLeavesTwoSerpents() {
        Serpent serpent = at(10, 6, 1, 6);
        Serpent back = serpent.splitAt(2);
        assertNotNull(back);
        assertEquals(2, serpent.chain().length());
        assertEquals(3, back.chain().length());
        assertEquals(new Cell(7, 6), back.chain().head());
        assertEquals(1, back.across(), "the back swims on the same way, until the new coral turns it");
        assertNull(at(3, 3, 1, 1).splitAt(0));
    }

    @Test
    void aHeadSwimsInFromTheSide() {
        Serpent serpent = new Serpent(Chain.line(new Cell(-1, Field.FLOOR_TOP), Direction.LEFT, 1), 1, reef);
        serpent.swim(2);
        assertEquals(new Cell(1, Field.FLOOR_TOP), serpent.chain().head());
    }
}
