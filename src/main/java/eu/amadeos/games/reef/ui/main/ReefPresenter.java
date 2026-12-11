package eu.amadeos.games.reef.ui.main;

import com.google.inject.Inject;
import eu.amadeos.commons.i18n.Messages;
import eu.amadeos.gameengine.score.HighScores;
import eu.amadeos.gameengine.score.Score;
import eu.amadeos.gameengine.swing.RenderMode;
import eu.amadeos.games.reef.domain.Difficulty;
import eu.amadeos.games.reef.domain.GameResult;
import eu.amadeos.games.reef.repository.ReefSettings;
import eu.amadeos.games.reef.ui.game.Arena;

import java.time.Instant;
import java.util.List;
import java.util.function.Supplier;

/**
 * Everything around the field, without Swing: the menu commands, the settings, pausing when the window
 * loses the focus, and the best results, a table for each difficulty. All methods run on the Swing thread.
 */
public final class ReefPresenter {
    private final ReefView view;
    private final Arena arena;
    private final Messages msg;
    private final ReefSettings settings;
    private final HighScores scores;
    private final Supplier<Instant> now;
    private Difficulty difficulty;

    @Inject
    public ReefPresenter(ReefView view, Arena arena, Messages msg, ReefSettings settings, HighScores scores) {
        this(view, arena, msg, settings, scores, Instant::now);
    }

    ReefPresenter(ReefView view, Arena arena, Messages msg, ReefSettings settings, HighScores scores,
                  Supplier<Instant> now) {
        this.view = view;
        this.arena = arena;
        this.msg = msg;
        this.settings = settings;
        this.scores = scores;
        this.now = now;
    }

    public void start() {
        boolean sound = settings.sound();
        RenderMode mode = settings.renderMode();
        difficulty = settings.difficulty();
        view.showOptions(sound, mode, difficulty);
        view.useRenderMode(mode);
        arena.setSound(sound);
        arena.setDifficulty(difficulty);
        arena.setBest(best());
        arena.onGameOver(this::gameOver);
        arena.showTitle();
    }

    public void newGame() {
        arena.newGame();
    }

    public void pause() {
        arena.pause();
    }

    /** The window lost the focus: nobody is at the keys, so a running game waits. */
    public void focusLost() {
        arena.pause();
    }

    public void setSound(boolean on) {
        settings.setSound(on);
        arena.setSound(on);
    }

    public void setRenderMode(RenderMode mode) {
        settings.setRenderMode(mode);
        view.useRenderMode(mode);
    }

    /** From the next game on; the title shows it at once. */
    public void setDifficulty(Difficulty difficulty) {
        this.difficulty = difficulty;
        settings.setDifficulty(difficulty);
        arena.setDifficulty(difficulty);
        arena.setBest(best());
    }

    public Difficulty difficulty() {
        return difficulty;
    }

    public void showScores() {
        view.showScores(difficulty, -1);
    }

    public void showAbout() {
        view.showAbout();
    }

    private long best() {
        List<Score> list = scores.list(difficulty.id());
        return list.isEmpty() ? 0 : list.getFirst().value();
    }

    /** A game ended: a good score enters the table of its difficulty. */
    void gameOver(GameResult result) {
        String table = result.difficulty().id();
        if (result.score() <= 0 || !scores.qualifies(table, result.score())) return;
        view.askName(msg.format("scores.reached", result.score(), result.wave())).ifPresent(name -> {
            int place = scores.add(table, new Score(name, result.score(), now.get()));
            arena.setBest(best());
            view.showScores(result.difficulty(), place);
        });
    }
}
