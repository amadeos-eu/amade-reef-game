package eu.amadeos.games.reef.bootstrap;

import eu.amadeos.commons.app.AmadeApplication;
import eu.amadeos.commons.app.AppInfo;
import eu.amadeos.gameengine.audio.Mixer;
import eu.amadeos.gameengine.input.Gamepads;
import eu.amadeos.games.reef.ui.game.ReefGame;
import eu.amadeos.games.reef.ui.main.ReefPresenter;
import eu.amadeos.games.reef.ui.main.ReefWindow;

public final class AmadeReefApplication {
    public static final AppInfo APP = new AppInfo("amade-reef-game", "Reef", "reef");

    private AmadeReefApplication() {
    }

    /** The version from the jar's manifest; "dev" when run from the IDE. */
    public static String version() {
        String version = AmadeReefApplication.class.getPackage().getImplementationVersion();
        return version == null ? "dev" : version;
    }

    // --8<-- [start:main]
    public static void main(String[] args) {
        AmadeApplication.launch(APP, injector -> {
            Mixer mixer = injector.getInstance(Mixer.class);
            mixer.start();
            Gamepads gamepads = injector.getInstance(Gamepads.class);
            ReefWindow window = injector.getInstance(ReefWindow.class);
            ReefPresenter presenter = injector.getInstance(ReefPresenter.class);
            ReefGame game = injector.getInstance(ReefGame.class);
            window.bind(presenter);
            presenter.start();
            window.whenClosed(() -> {
                game.stop();
                gamepads.close();
                mixer.close();
                System.exit(0);
            });
            window.setLocationByPlatform(true);
            window.setVisible(true);
            game.start(window.canvas());
        }, new ReefModule());
    }
    // --8<-- [end:main]
}
