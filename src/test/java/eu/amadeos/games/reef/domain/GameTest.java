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

class GameTest {
    private static final double STEP = 1.0 / 120;
    private static final Steering FIRE = Steering.keys(0, 0, true);

    private final List<Event> seen = new ArrayList<>();

    private void run(Game game, double seconds, Steering steering) {
        for (int i = 0; i < Math.round(seconds * 120); i++) {
            game.update(STEP, steering);
            seen.addAll(game.events());
        }
    }

    /** A game whose field holds only what the test puts there: no creatures, no clam. */
    private static Game quiet(long seed) {
        Game game = new Game(seed);
        game.skipIntro();
        game.calmDown();
        return game;
    }

    /** A serpent standing on {@code row}, head at {@code col}, swimming right, its body to the left. */
    private static Serpent serpent(Game game, int col, int row, int length) {
        return new Serpent(Chain.line(new Cell(col, row), Direction.LEFT, length), 1, game.reef());
    }

    private <E extends Event> List<E> events(Class<E> type) {
        return seen.stream().filter(type::isInstance).map(type::cast).toList();
    }

    @Test
    void theSameSeedPlaysTheSameGame() {
        Game a = new Game(42);
        Game b = new Game(42);
        for (int i = 0; i < 120 * 30; i++) {
            a.update(STEP, FIRE);
            b.update(STEP, FIRE);
        }
        assertEquals(a.score(), b.score());
        assertEquals(a.reef().count(), b.reef().count());
        assertEquals(a.segments(), b.segments());
    }

    @Test
    void aGameStartsWithOneLongSerpentAndAReef() {
        Game game = new Game(1);
        assertEquals(1, game.wave());
        assertEquals(1, game.serpents().size());
        assertEquals(Field.SERPENT_LENGTH, game.segments());
        assertTrue(game.inIntro());
        assertEquals(Difficulty.NORMAL.lives, game.lives());
        assertTrue(game.reef().count() >= Field.START_CORALS);
        assertTrue(Sub.free(game.sub().x(), game.sub().y(), game.reef()), "the sub starts in clear water");
    }

    // --8<-- [start:test-split]
    @Test
    void aShotSegmentBecomesACoralAndSplitsTheSerpent() {
        Game game = quiet(3);
        int col = (int) Math.round(game.sub().x());
        int row = Field.FLOOR_TOP - 1;
        for (int r = row; r < Field.ROWS - 1; r++) game.reef().remove(col, r);
        // Five segments just above the sea floor, the middle one right above the sub.
        game.putSerpents(List.of(serpent(game, col + 2, row, 5)));
        game.update(STEP, FIRE);
        run(game, 0.2, Steering.NONE);
        List<Event.SegmentHit> hits = events(Event.SegmentHit.class);
        assertEquals(1, hits.size());
        assertEquals(Field.SEGMENT_POINTS, hits.getFirst().points());
        assertEquals(2, game.serpents().size(), "two serpents now");
        assertEquals(4, game.segments());
        assertTrue(game.reef().has(col, row) || game.reef().has(col + 1, row), "a coral where the segment was");
        assertEquals(Field.SEGMENT_POINTS, game.score());
    }
    // --8<-- [end:test-split]

    @Test
    void aHeadIsWorthMore() {
        Game game = quiet(3);
        int col = (int) Math.round(game.sub().x());
        game.putSerpents(List.of(serpent(game, col - 1, Field.FLOOR_TOP - 1, 1)));
        for (int c = col - 2; c <= col + 2; c++) game.reef().remove(c, Field.FLOOR_TOP - 1);
        game.update(STEP, FIRE);
        run(game, 0.3, Steering.NONE);
        assertEquals(Field.HEAD_POINTS, game.score());
        assertTrue(game.serpents().isEmpty());
    }

    @Test
    void oneShotAtATimeTwoWithThePearl() {
        Game game = quiet(3);
        int col = (int) Math.round(game.sub().x());
        for (int r = 0; r < Field.ROWS - 1; r++) game.reef().remove(col, r);
        game.putSerpents(List.of(serpent(game, 2, 0, 1)));
        game.update(STEP, FIRE);
        game.update(STEP, FIRE);
        assertEquals(1, game.shots().size());
        game.putClam(new Clam(col, 12, 1e9));
        run(game, 0.5, Steering.NONE);
        assertEquals(1, events(Event.ClamShot.class).size());
        assertEquals(Field.DOUBLE_SHOT, game.doubleShot(), 0.6);
        game.update(STEP, FIRE);
        for (int i = 0; i < 6; i++) game.update(STEP, Steering.NONE);
        game.update(STEP, FIRE);
        assertEquals(2, game.shots().size());
    }

    @Test
    void aCoralBreaksAfterFourHits() {
        Game game = quiet(5);
        int col = (int) Math.round(game.sub().x());
        for (int r = 0; r < Field.ROWS - 1; r++) game.reef().remove(col, r);
        game.reef().grow(col, 15);
        game.putSerpents(List.of(serpent(game, 2, 0, 1)));
        run(game, 2, FIRE);
        assertFalse(game.reef().has(col, 15));
        assertEquals(4, events(Event.CoralHit.class).size());
        assertEquals(Field.CORAL_POINTS, game.score());
    }

    @Test
    void theSubCannotSwimThroughACoral() {
        Game game = quiet(7);
        game.moveSub(10, Field.ROWS - 1);
        game.reef().grow(12, Field.ROWS - 1);
        game.putSerpents(List.of(serpent(game, 2, 0, 1)));
        run(game, 1, Steering.keys(1, 0, false));
        assertTrue(game.sub().x() < 11.2, "stopped at the coral: " + game.sub().x());
        run(game, 1, Steering.keys(0, -1, false));
        assertEquals(Field.FLOOR_TOP, game.sub().y(), 1e-9, "and no higher than the sea floor");
    }

    @Test
    void theSubFollowsThePointer() {
        Game game = quiet(7);
        game.moveSub(10, Field.ROWS - 1);
        for (int c = 0; c < Field.COLUMNS; c++) {
            for (int r = Field.FLOOR_TOP; r < Field.ROWS; r++) game.reef().remove(c, r);
        }
        game.putSerpents(List.of(serpent(game, 2, 0, 1)));
        run(game, 1, new Steering(0, 0, 14, Field.FLOOR_TOP + 1, false));
        assertEquals(14, game.sub().x(), 1e-9);
        assertEquals(Field.FLOOR_TOP + 1, game.sub().y(), 1e-9);
    }

    // --8<-- [start:test-lost]
    @Test
    void aLostSubHealsTheReefAndTheSerpentsStartAgain() {
        Game game = quiet(9);
        game.moveSub(5, Field.ROWS - 1);
        game.reef().grow(20, 12);
        game.reef().hit(20, 12);
        game.reef().grow(21, 12);
        game.reef().sting(21, 12);
        // A serpent of four right next to the sub.
        game.putSerpents(List.of(serpent(game, 5, Field.ROWS - 1, 4)));
        game.update(STEP, Steering.NONE);
        assertNull(game.sub());
        assertEquals(Game.Phase.WAITING, game.phase());
        assertEquals(Difficulty.NORMAL.lives - 1, game.lives());
        run(game, Field.RESPAWN_SECONDS + 0.1, Steering.NONE);
        assertNotNull(game.sub());
        Event.Healed healed = events(Event.Healed.class).getFirst();
        assertTrue(healed.corals() >= 2);
        assertEquals(healed.corals() * Field.HEAL_POINTS, game.score());
        assertEquals(Field.CORAL_STRENGTH, game.reef().strength(20, 12));
        assertFalse(game.reef().stinging(21, 12));
        assertEquals(4, game.segments(), "the serpent keeps its segments");
        assertTrue(game.serpents().getFirst().chain().head().row() <= 1, "and comes in at the top again");
    }
    // --8<-- [end:test-lost]

    @Test
    void theLastSubEndsTheGame() {
        Game game = quiet(11);
        for (int i = 0; i < Difficulty.NORMAL.lives; i++) {
            game.moveSub(5, Field.ROWS - 1);
            game.putSerpents(List.of(serpent(game, 5, Field.ROWS - 1, 2)));
            run(game, Field.RESPAWN_SECONDS + 0.5, Steering.NONE);
        }
        assertEquals(Game.Phase.OVER, game.phase());
        Event.GameOver over = events(Event.GameOver.class).getFirst();
        assertEquals(new GameResult(game.score(), 1, Difficulty.NORMAL), over.result());
    }

    @Test
    void anEmptySeaStartsTheNextWaveWithMoreHeads() {
        Game game = quiet(13);
        game.putSerpents(List.of());
        run(game, 1.5, Steering.NONE);
        assertEquals(1, events(Event.WaveCleared.class).size());
        assertEquals(2, game.wave());
        assertEquals(2, game.serpents().size(), "one serpent and one single head");
        assertEquals(Field.SERPENT_LENGTH, game.segments());
    }

    @Test
    void pointsBringExtraSubs() {
        Game game = quiet(15);
        game.putScore(Field.EXTRA_SUB_EVERY - 10);
        int col = (int) Math.round(game.sub().x());
        for (int c = col - 2; c <= col + 2; c++) game.reef().remove(c, Field.FLOOR_TOP - 1);
        game.putSerpents(List.of(serpent(game, col - 1, Field.FLOOR_TOP - 1, 1)));
        game.update(STEP, FIRE);
        run(game, 0.3, Steering.NONE);
        assertEquals(Difficulty.NORMAL.lives + 1, game.lives());
        assertEquals(1, events(Event.ExtraSub.class).size());
    }

    // --8<-- [start:test-creatures]
    @Test
    void theCrabEatsCoralsOnTheSeaFloor() {
        Game game = quiet(17);
        game.moveSub(26, Field.ROWS - 1);
        game.reef().grow(3, Field.FLOOR_TOP + 2);
        game.putSerpents(List.of(serpent(game, 2, 0, 1)));
        game.putCreature(new Creature(Creature.Kind.CRAB, -1, Field.FLOOR_TOP + 2, 5, 0));
        run(game, 1.2, Steering.NONE);
        assertFalse(game.reef().has(3, Field.FLOOR_TOP + 2));
    }

    @Test
    void theRayMakesCoralsSting() {
        Game game = quiet(19);
        for (int c = 0; c < Field.COLUMNS; c++) game.reef().remove(c, 8);
        game.reef().grow(4, 8);
        game.reef().grow(9, 8);
        game.putSerpents(List.of(serpent(game, 2, 0, 1)));
        game.putCreature(new Creature(Creature.Kind.RAY, -1, 8, 6, 0));
        run(game, 2, Steering.NONE);
        assertTrue(game.reef().stinging(4, 8));
        assertTrue(game.reef().stinging(9, 8));
        assertEquals(2, events(Event.Stung.class).size());
    }

    @Test
    void theJellyfishTakesTwoHitsAndSinksFasterAfterTheFirst() {
        Game game = quiet(21);
        int col = (int) Math.round(game.sub().x());
        for (int r = 0; r < Field.ROWS - 1; r++) game.reef().remove(col, r);
        game.putSerpents(List.of(serpent(game, 2, 0, 1)));
        Creature jelly = new Creature(Creature.Kind.JELLY, col, 15, 0, 2);
        game.putCreature(jelly);
        run(game, 0.35, FIRE);
        assertEquals(1, jelly.hits());
        assertEquals(4, jelly.vy(), 1e-9);
        run(game, 0.6, FIRE);
        assertTrue(game.creatures().isEmpty());
        assertEquals(Field.JELLY_POINTS, game.score() - events(Event.CoralHit.class).stream()
                .filter(Event.CoralHit::destroyed).count() * Field.CORAL_POINTS);
    }
    // --8<-- [end:test-creatures]

    @Test
    void theCrabIsWorthMoreCloseToTheSub() {
        Game game = quiet(23);
        int col = (int) Math.round(game.sub().x());
        for (int r = 0; r < Field.ROWS - 1; r++) game.reef().remove(col, r);
        game.putSerpents(List.of(serpent(game, 2, 0, 1)));
        game.putCreature(new Creature(Creature.Kind.CRAB, col, Field.ROWS - 3, 0, 0));
        game.update(STEP, FIRE);
        run(game, 0.2, Steering.NONE);
        Event.CreatureHit hit = events(Event.CreatureHit.class).getFirst();
        assertEquals(Field.CRAB_POINTS[0], hit.points());
    }

    @Test
    void aHeadOnTheSeaFloorBringsMoreFromTheSides() {
        Game game = quiet(25);
        game.moveSub(26, Field.ROWS - 1);
        for (int c = 0; c < 20; c++) {
            for (int r = Field.FLOOR_TOP; r < Field.ROWS; r++) game.reef().remove(c, r);
        }
        game.putSerpents(List.of(serpent(game, 3, Field.FLOOR_TOP + 1, 3)));
        run(game, Field.REINFORCE_SECONDS + 0.2, Steering.NONE);
        assertTrue(game.serpents().size() >= 2, "a single head came in");
    }

    @Test
    void harderGamesAreFaster() {
        Game easy = new Game(27, Difficulty.EASY);
        Game hard = new Game(27, Difficulty.HARD);
        easy.skipIntro();
        hard.skipIntro();
        for (int i = 0; i < 60; i++) {
            easy.update(STEP, Steering.NONE);
            hard.update(STEP, Steering.NONE);
        }
        Chain e = easy.serpents().getFirst().chain();
        Chain h = hard.serpents().getFirst().chain();
        assertTrue(h.y(Field.SERPENT_LENGTH - 1) > e.y(Field.SERPENT_LENGTH - 1));
        assertEquals(4, easy.lives());
    }

    @Test
    void theDemoPilotScores() {
        Game game = new Game(31);
        Pilot pilot = new Pilot();
        for (int i = 0; i < 120 * 40 && game.phase() != Game.Phase.OVER; i++) game.update(STEP, pilot.steer(game));
        assertTrue(game.score() > 200, "score " + game.score());
    }
}
