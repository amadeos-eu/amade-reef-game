package eu.amadeos.games.reef.ui.game;

import eu.amadeos.commons.i18n.Messages;
import eu.amadeos.gameengine.audio.Mixer;
import eu.amadeos.gameengine.input.Gamepads;
import eu.amadeos.gameengine.input.Keyboard;
import eu.amadeos.gameengine.input.Mouse;
import eu.amadeos.gameengine.scene.Scene;
import eu.amadeos.games.reef.bootstrap.ReefModule;
import eu.amadeos.games.reef.domain.Creature;
import eu.amadeos.games.reef.domain.Event;
import eu.amadeos.games.reef.domain.Field;
import eu.amadeos.games.reef.domain.Game;
import eu.amadeos.games.reef.repository.ReefSettings;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.util.Locale;
import java.util.SplittableRandom;
import java.util.function.Predicate;

/**
 * The screenshots of the handbook chapter and the package, drawn without a screen: the title, the game
 * in the light look and in the dark look, all figures, and the icon. {@code ./gradlew screenshots -Pshots=<folder>}.
 */
public final class Screenshots {
    static final int SCALE = 2;

    private final ReefGame game;

    private Screenshots(boolean dark, long seed) throws Exception {
        Messages msg = Messages.load(ReefModule.class, ReefModule.MESSAGES, Locale.ENGLISH);
        long[] seeds = {seed};
        game = new ReefGame(new Keyboard(), new Mouse(), Gamepads.none(), msg,
                new ReefSettings(Files.createTempDirectory("reef").resolve("reef.properties")), () -> seeds[0]++,
                new SplittableRandom(seed), new Mixer(), Runnable::run, dark);
    }

    public static void main(String[] args) throws Exception {
        File dir = new File(args.length > 0 ? args[0] : "screenshots");
        dir.mkdirs();
        Screenshots light = new Screenshots(false, 21);
        light.steps(6 * 120);
        light.save(new File(dir, "title.png"), light.game.top());
        // The demo in the light look: a serpent split, a crab on the sea floor, a shot on its way.
        light.until(demo -> demo.wave() >= 2 && demo.serpents().size() >= 3 && demo.sub() != null
                && !demo.shots().isEmpty() && has(demo, Creature.Kind.CRAB)
                && demo.events().stream().anyMatch(e -> e instanceof Event.SegmentHit), 900);
        light.steps(2);
        light.saveWorld(new File(dir, "light.png"));
        Screenshots dark = new Screenshots(true, 5);
        dark.until(demo -> demo.wave() >= 3 && demo.sub() != null && demo.serpents().size() >= 4
                && (has(demo, Creature.Kind.JELLY) || has(demo, Creature.Kind.RAY)), 1800);
        dark.saveWorld(new File(dir, "dark.png"));
        figures(new File(dir, "figures.png"));
        for (int size : new int[]{16, 24, 32, 48, 64, 128, 256}) icon(new File(dir, "icon-" + size + ".png"), size);
    }

    private static boolean has(Game game, Creature.Kind kind) {
        return game.creatures().stream().anyMatch(c -> c.kind() == kind && c.x() > 1 && c.x() < Field.COLUMNS - 2
                && c.y() > 1);
    }

    private void steps(int n) {
        for (int i = 0; i < n; i++) game.update(ReefGame.STEP);
    }

    /** Runs the title's demo until {@code wanted} holds, at most {@code seconds}. */
    private void until(Predicate<Game> wanted, int seconds) {
        for (int i = 0; i < seconds * ReefGame.UPDATES_PER_SECOND; i++) {
            steps(1);
            Game demo = ((ReefGame.TitleScene) game.top()).demo();
            if (wanted.test(demo)) return;
        }
        throw new IllegalStateException("never happened");
    }

    private BufferedImage frame(boolean overlay) {
        BufferedImage image = new BufferedImage((int) Field.WIDTH * SCALE, (int) Field.HEIGHT * SCALE,
                BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.scale(SCALE, SCALE);
        game.render(g, 1);
        if (overlay) game.renderOverlay(g, 1);
        g.dispose();
        return image;
    }

    private void save(File file, Scene scene) throws Exception {
        ImageIO.write(frame(true), "png", file);
    }

    /** The world with the score band, as during a game. */
    private void saveWorld(File file) throws Exception {
        BufferedImage image = frame(false);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.scale(SCALE, SCALE);
        Game demo = ((ReefGame.TitleScene) game.top()).demo();
        new Hud(Messages.load(ReefModule.class, ReefModule.MESSAGES, Locale.ENGLISH), game.painter().smallSub())
                .status(g, demo, game.effects(), 48_210);
        g.dispose();
        ImageIO.write(image, "png", file);
    }

    /** Every figure, in the light look and in the dark one. */
    static void figures(File file) throws Exception {
        String[] names = {"Head", "Segment", "Sub", "Crab", "Jellyfish", "Ray", "Coral", "Anemone", "Pearl clam"};
        int cell = 120;
        BufferedImage image = new BufferedImage(cell * names.length, cell * 2, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        for (int row = 0; row < 2; row++) {
            boolean dark = row == 1;
            Figures f = new Figures(dark);
            g.setColor(dark ? new Color(0x06, 0x18, 0x2A) : new Color(0x6C, 0xC8, 0xD8));
            g.fillRect(0, row * cell, image.getWidth(), cell);
            for (int i = 0; i < names.length; i++) {
                AffineTransform t = g.getTransform();
                g.translate(i * cell + cell / 2.0, row * cell + cell / 2.0 - 8);
                g.scale(2, 2);
                switch (i) {
                    case 0 -> f.segment(g, 0, true, 1);
                    case 1 -> f.segment(g, 0, false, 1);
                    case 2 -> f.sub(g, false);
                    case 3 -> f.crab(g, 0);
                    case 4 -> f.jelly(g, 0, false);
                    case 5 -> f.ray(g, 1, 0);
                    case 6 -> f.coral(g, 1, 4, false);
                    case 7 -> f.coral(g, 1, 4, true);
                    default -> f.clam(g, true);
                }
                g.setTransform(t);
                g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
                g.setColor(dark ? Color.WHITE : new Color(0x0E, 0x2A, 0x38));
                int w = g.getFontMetrics().stringWidth(names[i]);
                g.drawString(names[i], i * cell + (cell - w) / 2, row * cell + cell - 10);
            }
        }
        g.dispose();
        ImageIO.write(image, "png", file);
    }

    /** The icon: a serpent winding past a coral, on a rounded patch of water. */
    static void icon(File file, int size) throws Exception {
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.scale(size / 48.0, size / 48.0);
        g.setPaint(new java.awt.GradientPaint(0, 2, new Color(0x86, 0xDC, 0xE6), 0, 46, new Color(0x22, 0x8C, 0xA8)));
        g.fillRoundRect(2, 2, 44, 44, 14, 14);
        Figures f = new Figures(false);
        AffineTransform t = g.getTransform();
        g.translate(35, 36);
        g.scale(0.8, 0.8);
        f.coral(g, 1, 4, false);
        g.setTransform(t);
        double[][] body = {{11, 33}, {13, 24}};
        for (double[] b : body) {
            g.translate(b[0], b[1]);
            g.scale(0.62, 0.62);
            f.segment(g, 0, false, 1);
            g.setTransform(t);
        }
        g.translate(22, 17);
        g.scale(0.72, 0.72);
        f.segment(g, 0, true, 1);
        g.dispose();
        ImageIO.write(image, "png", file);
    }
}
