package eu.amadeos.games.reef.ui.main;

import eu.amadeos.commons.i18n.Messages;
import eu.amadeos.gameengine.score.HighScores;
import eu.amadeos.gameengine.score.Ranking;
import eu.amadeos.gameengine.score.Score;
import eu.amadeos.gameengine.swing.RenderMode;
import eu.amadeos.games.reef.bootstrap.ReefModule;
import eu.amadeos.games.reef.domain.Difficulty;
import eu.amadeos.games.reef.domain.GameResult;
import eu.amadeos.games.reef.repository.ReefSettings;
import eu.amadeos.games.reef.ui.game.Arena;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReefPresenterTest {
    @TempDir
    Path dir;

    private final List<String> log = new ArrayList<>();
    private Consumer<GameResult> gameOver;
    private ReefPresenter presenter;
    private HighScores scores;
    private ReefSettings settings;

    private final ReefView view = new ReefView() {
        @Override
        public void showOptions(boolean sound, RenderMode mode, Difficulty difficulty) {
            log.add("options " + sound + " " + mode + " " + difficulty);
        }

        @Override
        public void useRenderMode(RenderMode mode) {
            log.add("mode " + mode);
        }

        @Override
        public Optional<String> askName(String message) {
            log.add("ask " + message);
            return Optional.of("Ada");
        }

        @Override
        public void showScores(Difficulty difficulty, int highlight) {
            log.add("scores " + difficulty + " " + highlight);
        }

        @Override
        public void showAbout() {
        }
    };

    private final Arena arena = new Arena() {
        @Override
        public void showTitle() {
            log.add("title");
        }

        @Override
        public void newGame() {
            log.add("new");
        }

        @Override
        public void pause() {
            log.add("pause");
        }

        @Override
        public void setSound(boolean on) {
            log.add("sound " + on);
        }

        @Override
        public void setDifficulty(Difficulty difficulty) {
            log.add("difficulty " + difficulty);
        }

        @Override
        public void setBest(long best) {
            log.add("best " + best);
        }

        @Override
        public void onGameOver(Consumer<GameResult> listener) {
            gameOver = listener;
        }
    };

    @BeforeEach
    void create() {
        Messages msg = Messages.load(ReefModule.class, ReefModule.MESSAGES, Locale.ENGLISH);
        settings = new ReefSettings(dir.resolve("reef.properties"));
        scores = new HighScores(dir.resolve("scores"), Ranking.HIGHER_WINS);
        scores.add("hard", new Score("Bo", 9000, Instant.EPOCH));
        presenter = new ReefPresenter(view, arena, msg, settings, scores, () -> Instant.EPOCH);
        presenter.start();
    }

    @Test
    void theSettingsAreAppliedAtStartAndKept() {
        assertEquals(List.of("options true DIRECT NORMAL", "mode DIRECT", "sound true", "difficulty NORMAL", "best 0",
                "title"), log);
        log.clear();
        presenter.setRenderMode(RenderMode.PIXEL);
        presenter.setSound(false);
        assertEquals(List.of("mode PIXEL", "sound false"), log);
        assertEquals(RenderMode.PIXEL, settings.renderMode());
    }

    @Test
    void eachDifficultyHasItsOwnBest() {
        log.clear();
        presenter.setDifficulty(Difficulty.HARD);
        assertEquals(List.of("difficulty HARD", "best 9000"), log);
        assertEquals(Difficulty.HARD, settings.difficulty());
        log.clear();
        presenter.showScores();
        assertEquals(List.of("scores HARD -1"), log);
    }

    @Test
    void aGoodScoreEntersTheTableOfTheGamesDifficulty() {
        log.clear();
        gameOver.accept(new GameResult(12340, 4, Difficulty.EASY));
        assertEquals(List.of("ask 12,340 points, wave 4.", "best 0", "scores EASY 0"), log);
        assertEquals("Ada", scores.list("easy").getFirst().name());
        assertTrue(scores.list("normal").isEmpty());
    }

    @Test
    void noPointsNoEntry() {
        log.clear();
        gameOver.accept(new GameResult(0, 1, Difficulty.NORMAL));
        assertEquals(List.of(), log);
    }

    @Test
    void losingTheFocusPausesTheGame() {
        log.clear();
        presenter.focusLost();
        presenter.newGame();
        assertEquals(List.of("pause", "new"), log);
    }
}
