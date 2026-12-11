package eu.amadeos.games.reef.bootstrap;

import com.google.inject.AbstractModule;
import com.google.inject.Provides;
import com.google.inject.Scopes;
import com.google.inject.Singleton;
import eu.amadeos.commons.app.AppInfo;
import eu.amadeos.commons.config.AppDirectories;
import eu.amadeos.commons.config.XdgDirectories;
import eu.amadeos.commons.i18n.Messages;
import eu.amadeos.gameengine.audio.Mixer;
import eu.amadeos.gameengine.input.Gamepads;
import eu.amadeos.gameengine.input.Keyboard;
import eu.amadeos.gameengine.input.Mouse;
import eu.amadeos.gameengine.random.SeededRandom;
import eu.amadeos.gameengine.score.HighScores;
import eu.amadeos.gameengine.score.PlayerName;
import eu.amadeos.gameengine.score.Ranking;
import eu.amadeos.games.reef.repository.ReefSettings;
import eu.amadeos.games.reef.ui.game.Arena;
import eu.amadeos.games.reef.ui.game.ReefGame;
import eu.amadeos.games.reef.ui.main.ReefPresenter;
import eu.amadeos.games.reef.ui.main.ReefView;
import eu.amadeos.games.reef.ui.main.ReefWindow;

import java.util.Locale;
import java.util.random.RandomGenerator;

/**
 * amade-reef-game bindings. Theme, language and the XDG directories come from
 * {@link eu.amadeos.commons.app.CommonsModule}.
 */
public final class ReefModule extends AbstractModule {
    /** The texts, {@code messages.properties} and its translations. */
    public static final String MESSAGES = "eu.amadeos.games.reef.messages";

    @Override
    protected void configure() {
        bind(ReefSettings.class).in(Scopes.SINGLETON);
        bind(Keyboard.class).in(Scopes.SINGLETON);
        bind(Mouse.class).in(Scopes.SINGLETON);
        bind(Mixer.class).in(Scopes.SINGLETON);
        bind(ReefGame.class).in(Scopes.SINGLETON);
        bind(Arena.class).to(ReefGame.class);
        bind(ReefWindow.class).in(Scopes.SINGLETON);
        bind(ReefView.class).to(ReefWindow.class);
        bind(ReefPresenter.class).in(Scopes.SINGLETON);
    }

    /** The best scores in {@code ~/.local/share/amadeos/games/reef}, a table for each difficulty. */
    @Provides
    @Singleton
    HighScores highScores(XdgDirectories xdg, AppInfo app) {
        return HighScores.of(xdg, app.configName(), Ranking.HIGHER_WINS);
    }

    @Provides
    @Singleton
    PlayerName playerName(AppDirectories directories) {
        return new PlayerName(directories.config(), System.getProperty("user.name"));
    }

    /** The gamepads, XInput on Windows, the joystick devices on Linux; none where neither works. */
    @Provides
    @Singleton
    Gamepads gamepads() {
        return Gamepads.open();
    }

    /** Chance for the effects only; the rules make their own from each game's seed. */
    @Provides
    RandomGenerator looks() {
        return new SeededRandom(SeededRandom.freshSeed());
    }

    /** The texts in the language {@code AmadeApplication} chose. */
    @Provides
    @Singleton
    Messages messages(Locale locale) {
        return Messages.load(ReefModule.class, MESSAGES, locale);
    }
}
