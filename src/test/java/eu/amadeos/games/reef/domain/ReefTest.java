package eu.amadeos.games.reef.domain;

import eu.amadeos.gameengine.random.SeededRandom;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReefTest {
    @Test
    void aCoralTakesFourHits() {
        Reef reef = new Reef();
        assertTrue(reef.grow(3, 3));
        assertFalse(reef.grow(3, 3), "one coral per cell");
        for (int i = 0; i < Field.CORAL_STRENGTH - 1; i++) assertFalse(reef.hit(3, 3));
        assertEquals(1, reef.strength(3, 3));
        assertTrue(reef.hit(3, 3));
        assertFalse(reef.has(3, 3));
    }

    @Test
    void healingRestoresDamagedCoralsAndAnemones() {
        Reef reef = new Reef();
        reef.grow(1, 1);
        reef.grow(2, 2);
        reef.grow(4, 4);
        reef.hit(1, 1);
        reef.sting(2, 2);
        assertEquals(2, reef.heal());
        assertEquals(Field.CORAL_STRENGTH, reef.strength(1, 1));
        assertFalse(reef.stinging(2, 2));
        assertEquals(0, reef.heal());
    }

    @Test
    void aScatteredReefLeavesTheTopRowFree() {
        Reef reef = Reef.scattered(new SeededRandom(3), Field.START_CORALS, Field.START_FLOOR_CORALS);
        assertEquals(Field.START_CORALS + Field.START_FLOOR_CORALS, reef.count());
        assertEquals(Field.START_FLOOR_CORALS, reef.onFloor());
        for (int c = 0; c < Field.COLUMNS; c++) assertFalse(reef.has(c, 0));
    }

    @Test
    void outsideTheFieldThereIsNothing() {
        Reef reef = new Reef();
        assertFalse(reef.grow(-1, 3));
        assertFalse(reef.has(Field.COLUMNS, 3));
        assertFalse(reef.hit(5, Field.ROWS));
    }
}
