package eu.amadeos.games.reef.ui.game;

import com.google.inject.Inject;
import eu.amadeos.commons.i18n.Messages;
import eu.amadeos.commons.i18n.Mnemonics;
import eu.amadeos.commons.swing.AmadeUI;
import eu.amadeos.commons.swing.EdtExecutor;
import eu.amadeos.gameengine.audio.Mixer;
import eu.amadeos.gameengine.input.Controls;
import eu.amadeos.gameengine.input.Gamepad;
import eu.amadeos.gameengine.input.Gamepads;
import eu.amadeos.gameengine.input.Keyboard;
import eu.amadeos.gameengine.input.Mouse;
import eu.amadeos.gameengine.loop.GameLoop;
import eu.amadeos.gameengine.random.SeededRandom;
import eu.amadeos.gameengine.scene.Scene;
import eu.amadeos.gameengine.scene.SceneStack;
import eu.amadeos.gameengine.swing.GameCanvas;
import eu.amadeos.games.reef.domain.Difficulty;
import eu.amadeos.games.reef.domain.Event;
import eu.amadeos.games.reef.domain.Field;
import eu.amadeos.games.reef.domain.Game;
import eu.amadeos.games.reef.domain.GameResult;
import eu.amadeos.games.reef.domain.Pilot;
import eu.amadeos.games.reef.domain.Steering;
import eu.amadeos.games.reef.repository.ReefSettings;

import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.util.concurrent.Executor;
import java.util.function.Consumer;
import java.util.function.LongSupplier;
import java.util.random.RandomGenerator;

/**
 * The running game: the loop, the controls, the effects and the scenes (the title with the computer
 * playing, a game, the pause screen, the end of a game). Everything here runs on the game loop thread,
 * except the {@link Arena} methods, which only post commands to it.
 */
public final class ReefGame implements Arena {
    /** The actions of the game; which keys trigger them comes from the settings. */
    public enum Action { LEFT, RIGHT, UP, DOWN, FIRE, PAUSE, START }

    static final int UPDATES_PER_SECOND = 120;
    static final int FRAMES_PER_SECOND = 60;
    static final double STEP = 1.0 / UPDATES_PER_SECOND;

    private final Keyboard keyboard;
    private final Mouse mouse;
    private final Gamepads gamepads;
    private final Controls<Action> controls;
    private final Messages msg;
    private final LongSupplier seeds;
    private final Executor ui;
    private final Mixer mixer;
    private final ReefPainter painter;
    private final Hud hud;
    private final Effects effects;
    private final Pilot pilot = new Pilot();
    private final SceneStack scenes = new SceneStack();
    private volatile Consumer<GameResult> onGameOver = result -> { };
    private volatile Difficulty difficulty = Difficulty.NORMAL;
    private volatile long best;
    private GameLoop loop;

    @Inject
    public ReefGame(Keyboard keyboard, Mouse mouse, Gamepads gamepads, Messages msg, ReefSettings settings,
                    RandomGenerator looks, Mixer mixer, EdtExecutor ui) {
        this(keyboard, mouse, gamepads, msg, settings, SeededRandom::freshSeed, looks, mixer, (Executor) ui,
                AmadeUI.theme() != null && AmadeUI.theme().isDark());
    }

    /**
     * @param seeds the seed of each new game
     * @param looks chance for the bubbles, apart from the rules' own
     * @param dark  the reef at night (for a dark desktop theme) instead of in the sun
     */
    ReefGame(Keyboard keyboard, Mouse mouse, Gamepads gamepads, Messages msg, ReefSettings settings,
             LongSupplier seeds, RandomGenerator looks, Mixer mixer, Executor ui, boolean dark) {
        this.keyboard = keyboard;
        this.mouse = mouse;
        this.gamepads = gamepads;
        this.msg = msg;
        this.seeds = seeds;
        this.mixer = mixer;
        this.ui = ui;
        this.painter = new ReefPainter(dark);
        this.hud = new Hud(msg, painter.smallSub());
        this.effects = new Effects(mixer, looks);
        this.difficulty = settings.difficulty();
        // --8<-- [start:controls]
        controls = new Controls<>(Action.class, keyboard)
                .bind(Action.LEFT, settings.keys("left", KeyEvent.VK_LEFT, KeyEvent.VK_A))
                .bind(Action.RIGHT, settings.keys("right", KeyEvent.VK_RIGHT, KeyEvent.VK_D))
                .bind(Action.UP, settings.keys("up", KeyEvent.VK_UP, KeyEvent.VK_W))
                .bind(Action.DOWN, settings.keys("down", KeyEvent.VK_DOWN, KeyEvent.VK_S))
                .bind(Action.FIRE, settings.keys("fire", KeyEvent.VK_SPACE, KeyEvent.VK_CONTROL))
                .bind(Action.PAUSE, settings.keys("pause", KeyEvent.VK_P, KeyEvent.VK_ESCAPE))
                .bind(Action.START, KeyEvent.VK_ENTER, KeyEvent.VK_SPACE);
        // Every gamepad steers the one sub: the d-pad or the left stick moves, A or B fires, Start pauses.
        for (Gamepad pad : gamepads.pads()) {
            controls.bind(Action.LEFT, pad, Gamepad.Button.LEFT)
                    .bind(Action.RIGHT, pad, Gamepad.Button.RIGHT)
                    .bind(Action.UP, pad, Gamepad.Button.UP)
                    .bind(Action.DOWN, pad, Gamepad.Button.DOWN)
                    .bind(Action.FIRE, pad, Gamepad.Button.A, Gamepad.Button.B)
                    .bind(Action.PAUSE, pad, Gamepad.Button.START)
                    .bind(Action.START, pad, Gamepad.Button.A, Gamepad.Button.START);
        }
        // --8<-- [end:controls]
        scenes.push(new TitleScene());
    }

    /** Starts the loop; the canvas draws the scenes' worlds and then their overlays. */
    public void start(GameCanvas canvas) {
        loop = new GameLoop(UPDATES_PER_SECOND, FRAMES_PER_SECOND, this::update, canvas::render);
        loop.start();
    }

    public void stop() {
        if (loop != null) loop.stop();
        effects.quiet();
    }

    void update(double seconds) {
        keyboard.poll();
        mouse.poll();
        gamepads.poll();
        scenes.update(seconds);
    }

    /** Enter, Space, a click or a gamepad's A or Start: on to the next screen. */
    private boolean proceed() {
        return controls.wasPressed(Action.START) || mouse.wasPressed(MouseEvent.BUTTON1);
    }

    public void render(Graphics2D g, double alpha) {
        scenes.render(g, alpha);
    }

    public void renderOverlay(Graphics2D g, double alpha) {
        scenes.renderOverlay(g, alpha);
    }

    // ---- Arena: called on the Swing thread, carried out on the loop thread -----------------------

    @Override
    public void showTitle() {
        run(() -> scenes.replace(new TitleScene()));
    }

    @Override
    public void newGame() {
        run(() -> scenes.replace(new PlayScene()));
    }

    @Override
    public void pause() {
        run(() -> {
            if (scenes.top() instanceof PlayScene) scenes.push(new PauseScene());
        });
    }

    @Override
    public void setSound(boolean on) {
        mixer.setMuted(!on);
        if (!on) effects.quiet();
    }

    @Override
    public void setDifficulty(Difficulty difficulty) {
        this.difficulty = difficulty;
    }

    @Override
    public void setBest(long best) {
        this.best = best;
    }

    @Override
    public void onGameOver(Consumer<GameResult> listener) {
        onGameOver = listener;
    }

    private void run(Runnable command) {
        if (loop != null && loop.running()) loop.post(command);
        else command.run();
    }

    // ---- for tests -------------------------------------------------------------------------------

    Scene top() {
        return scenes.top();
    }

    int sceneCount() {
        return scenes.size();
    }

    ReefPainter painter() {
        return painter;
    }

    Effects effects() {
        return effects;
    }

    // ---- the scenes ------------------------------------------------------------------------------

    /** The computer plays, silently, game after game; Enter, Space or a click starts a game. */
    final class TitleScene implements Scene {
        private Game demo;
        private double over;

        TitleScene() {
            effects.clear();
            startDemo();
        }

        private void startDemo() {
            demo = new Game(seeds.getAsLong(), Difficulty.NORMAL);
            over = 0;
        }

        @Override
        public void update(double seconds) {
            if (proceed()) {
                scenes.replace(new PlayScene());
                return;
            }
            demo.update(seconds, pilot.steer(demo));
            effects.react(demo.events(), false);
            effects.update(seconds, demo, false);
            if (demo.phase() == Game.Phase.OVER) {
                over += seconds;
                if (over > 3) startDemo();
            }
        }

        @Override
        public void render(Graphics2D g, double alpha) {
            painter.paint(g, demo, effects, alpha);
        }

        @Override
        public void renderOverlay(Graphics2D g, double alpha) {
            hud.veil(g);
            hud.text(g, msg.get("window.title"), 150, 52, true, Hud.GOLD);
            hud.text(g, msg.get("title.start"), 196, 15, false, Hud.CHALK);
            hud.text(g, msg.format("title.difficulty", Mnemonics.strip(msg.get("difficulty." + difficulty.id()))), 220, 12, false, Hud.FOAM);
            hud.text(g, msg.get("title.keys"), 284, 11, false, Hud.CHALK);
            hud.text(g, msg.get("title.mouse"), 302, 11, false, Hud.CHALK);
            hud.text(g, msg.get("title.pad"), 320, 11, false, Hud.CHALK);
            hud.text(g, msg.get("title.screen"), 338, 11, false, Hud.CHALK);
        }

        Game demo() {
            return demo;
        }
    }

    // --8<-- [start:play]
    /**
     * A game. The keys, a gamepad or the mouse move the sub: once the mouse moves over the field, the sub
     * swims towards the pointer, until a key moves it again. Holding Space or the left button fires.
     */
    final class PlayScene implements Scene {
        private final Game game = new Game(seeds.getAsLong(), difficulty);
        private boolean mouseSteers;

        PlayScene() {
            effects.clear();
            effects.react(game.events(), true);    // the first wave's start: its tune
        }

        @Override
        public void update(double seconds) {
            if (controls.wasPressed(Action.PAUSE)) {
                effects.quiet();
                scenes.push(new PauseScene());
                return;
            }
            game.update(seconds, steering());
            effects.react(game.events(), true);
            effects.update(seconds, game, true);
            for (Event event : game.events()) {
                if (event instanceof Event.GameOver(GameResult result)) {
                    scenes.replace(new OverScene(game, result));
                    Consumer<GameResult> listener = onGameOver;
                    ui.execute(() -> listener.accept(result));
                }
            }
        }

        private Steering steering() {
            int x = controls.axis(Action.LEFT, Action.RIGHT);
            int y = controls.axis(Action.UP, Action.DOWN);
            if (x != 0 || y != 0) mouseSteers = false;
            else if (mouse.wasMoved()) mouseSteers = true;
            boolean fire = controls.isDown(Action.FIRE) || mouse.isDown(MouseEvent.BUTTON1);
            if (mouseSteers && !Double.isNaN(mouse.x())) {
                // From logical units to cells: the centre of column 0 is at half a cell.
                double col = mouse.x() / Field.CELL - 0.5;
                double row = (mouse.y() - Field.TOP) / Field.CELL - 0.5;
                return new Steering(0, 0, col, row, fire);
            }
            return Steering.keys(x, y, fire);
        }
        // --8<-- [end:play]

        @Override
        public void render(Graphics2D g, double alpha) {
            painter.paint(g, game, effects, alpha);
        }

        @Override
        public void renderOverlay(Graphics2D g, double alpha) {
            hud.status(g, game, effects, best);
            if (game.inIntro() && game.phase() == Game.Phase.PLAYING && game.sub() != null) {
                hud.text(g, msg.format("play.wave", game.wave()), 190, 26, true, Hud.GOLD);
            }
            if (game.doubleShot() > 0) {
                hud.text(g, msg.format("play.double", (int) Math.ceil(game.doubleShot())), 390, 11, true, Hud.GOLD);
            }
        }

        Game game() {
            return game;
        }

        boolean mouseSteers() {
            return mouseSteers;
        }
    }

    /** Drawn over the frozen game until P, Esc, Enter, Space or a click. */
    final class PauseScene implements Scene {
        @Override
        public void update(double seconds) {
            if (controls.wasPressed(Action.PAUSE) || proceed()) scenes.pop();
        }

        @Override
        public void render(Graphics2D g, double alpha) {
        }

        @Override
        public void renderOverlay(Graphics2D g, double alpha) {
            hud.veil(g);
            hud.text(g, msg.get("pause.title"), 190, 34, true, Hud.CHALK);
            hud.text(g, msg.get("pause.continue"), 226, 14, false, Hud.CHALK);
        }
    }

    /** The end: the serpents swim on, the score stays; Enter, Space or a click leads back to the title. */
    final class OverScene implements Scene {
        private final Game game;
        private final GameResult result;
        private double shown;

        OverScene(Game game, GameResult result) {
            this.game = game;
            this.result = result;
        }

        @Override
        public void update(double seconds) {
            game.update(seconds, Steering.NONE);
            effects.update(seconds, game, false);
            shown += seconds;
            // A short wait, so a held fire button does not skip the end.
            if (shown > 1.5 && proceed()) scenes.replace(new TitleScene());
        }

        @Override
        public void render(Graphics2D g, double alpha) {
            painter.paint(g, game, effects, alpha);
        }

        @Override
        public void renderOverlay(Graphics2D g, double alpha) {
            hud.status(g, game, effects, best);
            hud.veil(g);
            hud.text(g, msg.get("over.lost"), 180, 34, true, Hud.GOLD);
            hud.text(g, msg.format("over.score", result.score(), result.wave()), 216, 15, false, Hud.CHALK);
            hud.text(g, msg.get("over.continue"), 248, 13, false, Hud.CHALK);
        }
    }
}
