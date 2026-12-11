package eu.amadeos.games.reef.ui.main;

import com.google.inject.Inject;
import eu.amadeos.commons.i18n.Messages;
import eu.amadeos.commons.i18n.Mnemonics;
import eu.amadeos.commons.swing.EdtExecutor;
import eu.amadeos.gameengine.input.Keyboard;
import eu.amadeos.gameengine.input.Mouse;
import eu.amadeos.gameengine.score.HighScores;
import eu.amadeos.gameengine.score.PlayerName;
import eu.amadeos.gameengine.swing.FullScreen;
import eu.amadeos.gameengine.swing.GameCanvas;
import eu.amadeos.gameengine.swing.GameMenus;
import eu.amadeos.gameengine.swing.GameTexts;
import eu.amadeos.gameengine.swing.HighScoreDialog;
import eu.amadeos.gameengine.swing.RenderMode;
import eu.amadeos.games.reef.bootstrap.AmadeReefApplication;
import eu.amadeos.games.reef.domain.Difficulty;
import eu.amadeos.games.reef.domain.Field;
import eu.amadeos.games.reef.ui.game.ReefGame;

import javax.swing.*;
import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The game window: a menu and the field, a {@link GameCanvas} the game loop draws on. The window can be
 * resized or switched to full screen with F11; the field scales with it, in the render mode chosen under
 * <i>Game → Graphics</i>.
 */
public final class ReefWindow extends JFrame implements ReefView {
    private final Messages msg;
    private final GameMenus menus = new GameMenus(GameTexts.load());
    private final HighScores scores;
    private final PlayerName playerName;
    private final GameCanvas canvas;
    private final FullScreen fullScreen;
    private final JCheckBoxMenuItem sound;
    private final Map<Difficulty, JRadioButtonMenuItem> difficulties = new EnumMap<>(Difficulty.class);
    private JMenu graphics;
    private ReefPresenter presenter;

    @Inject
    public ReefWindow(Messages msg, HighScores scores, PlayerName playerName, ReefGame game, Keyboard keyboard,
                        Mouse mouse) {
        super(msg.get("window.title"));
        EdtExecutor.requireEdt();
        this.msg = msg;
        this.scores = scores;
        this.playerName = playerName;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        java.net.URL icon = getClass().getResource("/icons/amade-reef-game.png");
        if (icon != null) setIconImage(new ImageIcon(icon).getImage());

        // --8<-- [start:canvas]
        // The canvas is a heavyweight AWT component: lightweight menus would open behind it.
        JPopupMenu.setDefaultLightWeightPopupEnabled(false);
        ToolTipManager.sharedInstance().setLightWeightPopupEnabled(false);
        // Two layers: the world, and the overlay with score and texts, always at the screen's full size.
        canvas = new GameCanvas((int) Field.WIDTH, (int) Field.HEIGHT, game::render, game::renderOverlay);
        keyboard.attach(canvas);
        // The sub swims towards the mouse, the button fires; a cross-hair shows where it points.
        mouse.attach(canvas);
        canvas.setCursor(Cursor.getPredefinedCursor(Cursor.CROSSHAIR_CURSOR));
        // The field is tall and narrow: twice its logical size where the screen has room for it.
        canvas.setPreferredSize(startSize());
        // --8<-- [end:canvas]
        getContentPane().add(canvas, BorderLayout.CENTER);
        fullScreen = new FullScreen(this, canvas);
        sound = Mnemonics.apply(new JCheckBoxMenuItem(), msg.get("menu.game.sound"));
        sound.setName("game-sound");
        sound.addActionListener(e -> {
            presenter.setSound(sound.isSelected());
            canvas.requestFocusInWindow();
        });
        setJMenuBar(menuBar());
        // Another program took the focus: pause. Not while switching to or from full screen, though.
        fullScreen.whenDeactivated(() -> {
            if (presenter != null) presenter.focusLost();
        });
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowActivated(WindowEvent e) {
                canvas.requestFocusInWindow();
            }
        });
        pack();
    }

    /** Connects the window with the presenter; call once before {@link ReefPresenter#start()}. */
    public void bind(ReefPresenter presenter) {
        this.presenter = presenter;
    }

    public GameCanvas canvas() {
        return canvas;
    }

    public FullScreen fullScreen() {
        return fullScreen;
    }

    /** Runs the action when the window closes, but not when it only switches to or from full screen. */
    public void whenClosed(Runnable action) {
        fullScreen.whenClosed(action);
    }

    // --8<-- [start:menu]
    private JMenuBar menuBar() {
        JMenu game = menus.game();
        game.add(focusing(menus.newGame(() -> presenter.newGame())));
        // No shortcut: P is the game's own pause key.
        JMenuItem pause = Mnemonics.apply(new JMenuItem(), msg.get("menu.game.pause"));
        pause.setName("game-pause");
        pause.addActionListener(e -> presenter.pause());
        game.add(focusing(pause));
        game.addSeparator();
        game.add(sound);
        game.add(difficultyMenu());
        graphics = menus.graphics(RenderMode.DIRECT, mode -> {
            presenter.setRenderMode(mode);
            canvas.requestFocusInWindow();
        });
        game.add(graphics);
        game.add(focusing(menus.frameTimes(canvas::setShowFrameTimes)));
        game.add(focusing(menus.fullScreen(fullScreen::toggle)));
        game.addSeparator();
        game.add(menus.highScores(() -> presenter.showScores()));
        game.addSeparator();
        game.add(menus.exit(this::dispose));
        JMenu help = menus.help();
        help.add(menus.about(msg.get("window.title"), () -> presenter.showAbout()));
        JMenuBar bar = new JMenuBar();
        bar.add(game);
        bar.add(help);
        return bar;
    }
    // --8<-- [end:menu]

    /** Easy, Normal, Hard: from the next game on, each with its own best scores. */
    private JMenu difficultyMenu() {
        JMenu menu = Mnemonics.apply(new JMenu(), msg.get("menu.game.difficulty"));
        menu.setName("game-difficulty");
        ButtonGroup group = new ButtonGroup();
        for (Difficulty d : Difficulty.values()) {
            JRadioButtonMenuItem item = Mnemonics.apply(new JRadioButtonMenuItem(), msg.get("difficulty." + d.id()));
            item.setName("game-difficulty-" + d.id());
            item.addActionListener(e -> {
                presenter.setDifficulty(d);
                canvas.requestFocusInWindow();
            });
            group.add(item);
            menu.add(item);
            difficulties.put(d, item);
        }
        return menu;
    }

    /** The logical size times the largest whole number up to 2 that leaves room for the menu and the panel. */
    static Dimension startSize() {
        int w = (int) Field.WIDTH;
        int h = (int) Field.HEIGHT;
        if (GraphicsEnvironment.isHeadless()) return new Dimension(w * 2, h * 2);
        Rectangle screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        double scale = Math.min(2, Math.min((screen.height - 90) / (double) h, (screen.width - 40) / (double) w));
        scale = Math.max(1, scale);
        return new Dimension((int) Math.round(w * scale), (int) Math.round(h * scale));
    }

    /** After a menu command the keys belong to the game again. */
    private <T extends JMenuItem> T focusing(T item) {
        item.addActionListener(e -> canvas.requestFocusInWindow());
        return item;
    }

    // ---- ReefView ------------------------------------------------------------------------------

    @Override
    public void showOptions(boolean soundOn, RenderMode mode, Difficulty difficulty) {
        sound.setSelected(soundOn);
        difficulties.get(difficulty).setSelected(true);
        for (int i = 0; i < graphics.getItemCount(); i++) {
            JMenuItem item = graphics.getItem(i);
            item.setSelected(("game-graphics-" + mode.id()).equals(item.getName()));
        }
    }

    @Override
    public void useRenderMode(RenderMode mode) {
        canvas.setRenderMode(mode);
    }

    @Override
    public Optional<String> askName(String message) {
        Optional<String> name = HighScoreDialog.askName(this, message, playerName);
        canvas.requestFocusInWindow();
        return name;
    }

    @Override
    public void showScores(Difficulty difficulty, int highlight) {
        List<HighScoreDialog.Table> tables = new ArrayList<>();
        for (Difficulty d : Difficulty.values()) {
            tables.add(new HighScoreDialog.Table(d.id(), msg.get("difficulty." + d.id())));
        }
        HighScoreDialog.show(this, scores, tables, points -> msg.format("scores.result", points), difficulty.id(),
                highlight);
        canvas.requestFocusInWindow();
    }

    @Override
    public void showAbout() {
        // Swing's HTML only wraps lines with a fixed body width.
        JOptionPane.showMessageDialog(this,
                "<html><body style='width: 320px'><center><h2>"
                        + msg.get("window.title") + " " + AmadeReefApplication.version() + "</h2>"
                        + "<p>" + msg.get("dialog.about.text") + "</p><br>"
                        + "<p>" + msg.get("dialog.about.rules") + "</p><br>"
                        + "<small>amade-reef-game &bull; &copy; 2026 datazuul.com &bull; EUPL-1.2</small>"
                        + "</center></html>",
                Mnemonics.strip(menus.texts().format("menu.help.about", msg.get("window.title"))),
                JOptionPane.INFORMATION_MESSAGE);
        canvas.requestFocusInWindow();
    }
}
