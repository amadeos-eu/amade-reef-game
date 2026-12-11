package eu.amadeos.games.reef.ui.game;

import eu.amadeos.commons.i18n.Messages;
import eu.amadeos.gameengine.audio.Mixer;
import eu.amadeos.gameengine.input.Gamepads;
import eu.amadeos.gameengine.input.Keyboard;
import eu.amadeos.gameengine.input.Mouse;
import eu.amadeos.games.reef.bootstrap.ReefModule;
import eu.amadeos.games.reef.domain.Difficulty;
import eu.amadeos.games.reef.domain.Field;
import eu.amadeos.games.reef.domain.Game;
import eu.amadeos.games.reef.domain.GameResult;
import eu.amadeos.games.reef.repository.ReefSettings;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The game without a window and without the loop thread: the test presses keys and moves the mouse, and
 * calls the steps itself, so everything happens in order on the test thread.
 */
class ReefGameTest {
    private static final double STEP = ReefGame.STEP;

    @TempDir
    Path dir;

    private final long[] now = {0};
    private final Keyboard keyboard = new Keyboard(() -> now[0]);
    private final Mouse mouse = new Mouse();
    private final List<GameResult> results = new ArrayList<>();
    private ReefGame game;

    @BeforeEach
    void create() {
        game = make(false);
    }

    private ReefGame make(boolean dark) {
        Messages msg = Messages.load(ReefModule.class, ReefModule.MESSAGES, Locale.ENGLISH);
        ReefGame g = new ReefGame(keyboard, mouse, Gamepads.none(), msg, new ReefSettings(dir.resolve("reef.properties")),
                () -> 77L, new SplittableRandom(4), new Mixer(), Runnable::run, dark);
        g.onGameOver(results::add);
        return g;
    }

    private void tap(int key) {
        keyboard.pressed(key, now[0]);
        keyboard.released(key, now[0] + 1_000_000);
        steps(1);
    }

    private void steps(int n) {
        for (int i = 0; i < n; i++) {
            now[0] += (long) (STEP * 1e9);
            game.update(STEP);
        }
    }

    private void seconds(double seconds) {
        steps((int) Math.round(seconds * ReefGame.UPDATES_PER_SECOND));
    }

    private ReefGame.PlayScene play() {
        tap(KeyEvent.VK_ENTER);
        return assertInstanceOf(ReefGame.PlayScene.class, game.top());
    }

    @Test
    void enterStartsAGameAndSpaceFires() {
        assertInstanceOf(ReefGame.TitleScene.class, game.top());
        ReefGame.PlayScene play = play();
        assertEquals(0, play.game().shots().size());
        keyboard.pressed(KeyEvent.VK_SPACE, now[0]);
        steps(1);
        assertEquals(1, play.game().shots().size());
    }

    @Test
    void theKeysMoveTheSub() {
        ReefGame.PlayScene play = play();
        double x = play.game().sub().x();
        keyboard.pressed(KeyEvent.VK_LEFT, now[0]);
        seconds(0.25);
        keyboard.released(KeyEvent.VK_LEFT, now[0]);
        assertTrue(play.game().sub().x() < x - 1, "left");
        keyboard.pressed(KeyEvent.VK_W, now[0]);
        seconds(0.25);
        assertTrue(play.game().sub().y() < Field.ROWS - 1.5, "and up");
    }

    // --8<-- [start:test-mouse]
    @Test
    void theSubSwimsToThePointerUntilAKeyMovesIt() {
        ReefGame.PlayScene play = play();
        Game g = play.game();
        for (int c = 0; c < Field.COLUMNS; c++) {
            for (int r = Field.FLOOR_TOP; r < Field.ROWS; r++) g.reef().remove(c, r);
        }
        mouse.moved(Field.x(20), Field.y(Field.FLOOR_TOP + 2));
        seconds(1);
        assertTrue(play.mouseSteers());
        assertEquals(20, g.sub().x(), 1e-6, "under the pointer");
        assertEquals(Field.FLOOR_TOP + 2, g.sub().y(), 1e-6);
        mouse.pressed(MouseEvent.BUTTON1);
        steps(1);
        mouse.released(MouseEvent.BUTTON1);
        assertEquals(1, g.shots().size(), "the button fires");
        keyboard.pressed(KeyEvent.VK_LEFT, now[0]);
        seconds(0.2);
        assertFalse(play.mouseSteers(), "a key takes over again");
    }
    // --8<-- [end:test-mouse]

    @Test
    void pFreezesTheGameAndAClickContinuesIt() {
        ReefGame.PlayScene play = play();
        seconds(Field.WAVE_INTRO + 0.5);
        tap(KeyEvent.VK_P);
        assertEquals(2, game.sceneCount());
        double y = play.game().serpents().getFirst().chain().y(0);
        double x = play.game().serpents().getFirst().chain().x(0);
        seconds(1);
        assertEquals(x, play.game().serpents().getFirst().chain().x(0), "frozen");
        mouse.pressed(MouseEvent.BUTTON1);
        steps(1);
        mouse.released(MouseEvent.BUTTON1);
        seconds(0.5);
        assertNotEquals(x + y, play.game().serpents().getFirst().chain().x(0)
                + play.game().serpents().getFirst().chain().y(0), "swims on");
    }

    @Test
    void aSubThatDoesNothingIsLostAndTheResultReachesThePresenter() {
        ReefGame.PlayScene play = play();
        for (int i = 0; i < 30 * 60 * 120 && results.isEmpty(); i++) steps(1);
        assertEquals(1, results.size());
        assertEquals(Game.Phase.OVER, play.game().phase());
        assertEquals(Difficulty.NORMAL, results.getFirst().difficulty());
        assertInstanceOf(ReefGame.OverScene.class, game.top());
        seconds(2);
        tap(KeyEvent.VK_ENTER);
        assertInstanceOf(ReefGame.TitleScene.class, game.top());
    }

    @Test
    void theNextGameHasTheChosenDifficulty() {
        game.setDifficulty(Difficulty.EASY);
        ReefGame.PlayScene play = play();
        assertEquals(Difficulty.EASY, play.game().difficulty());
        assertEquals(Difficulty.EASY.lives, play.game().lives());
    }

    @Test
    void theDemoShootsSegmentsAndBubblesBurst() {
        boolean burst = false;
        for (int i = 0; i < 40 * 120 && !burst; i++) {
            steps(1);
            ReefGame.TitleScene title = (ReefGame.TitleScene) game.top();
            burst = title.demo().score() > 0;
        }
        assertTrue(burst, "a segment was hit");
        assertTrue(game.effects().particles().count() > 0);
    }

    @Test
    void everySceneDrawsWorldAndOverlayInBothLooks() {
        for (boolean dark : new boolean[]{false, true}) {
            game = make(dark);
            BufferedImage image = new BufferedImage((int) Field.WIDTH, (int) Field.HEIGHT, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = image.createGraphics();
            seconds(2);
            game.render(g, 0.5);
            game.renderOverlay(g, 0.5);
            ReefGame.PlayScene play = play();
            game.render(g, 0.5);
            game.renderOverlay(g, 0.5);
            // The sub's yellow hull, just below its centre.
            int rgb = image.getRGB((int) Field.x(play.game().sub().x()), (int) Field.y(play.game().sub().y()) + 4);
            assertTrue(((rgb >> 16) & 0xFF) > 180 && ((rgb >> 8) & 0xFF) > 120 && (rgb & 0xFF) < 100,
                    "yellow: " + Integer.toHexString(rgb));
            int water = image.getRGB(3, (int) Field.TOP + 40) & 0xFFFFFF;
            assertEquals(dark, ((water >> 8) & 0xFF) < 0x60, "the water: " + Integer.toHexString(water));
            seconds(Field.WAVE_INTRO + 3);
            tap(KeyEvent.VK_P);
            game.render(g, 0.5);
            game.renderOverlay(g, 0.5);
            g.dispose();
        }
    }
}
