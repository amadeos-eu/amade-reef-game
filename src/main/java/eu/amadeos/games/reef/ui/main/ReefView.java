package eu.amadeos.games.reef.ui.main;

import eu.amadeos.gameengine.swing.RenderMode;
import eu.amadeos.games.reef.domain.Difficulty;

import java.util.Optional;

/** What {@link ReefPresenter} needs from the window; tests replace it. The field itself is the game's. */
public interface ReefView {
    /** Shows the settings in the menu. */
    void showOptions(boolean sound, RenderMode mode, Difficulty difficulty);

    /** Switches the canvas to a render mode. */
    void useRenderMode(RenderMode mode);

    /** Asks for the player's name after a good result; empty if cancelled. */
    Optional<String> askName(String message);

    /** Shows the best results of a difficulty; {@code highlight} -1 for no new entry. */
    void showScores(Difficulty difficulty, int highlight);

    void showAbout();
}
