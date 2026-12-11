package eu.amadeos.games.reef.ui.game;

import eu.amadeos.gameengine.audio.Mixer;
import eu.amadeos.gameengine.fx.Particles;
import eu.amadeos.games.reef.domain.Creature;
import eu.amadeos.games.reef.domain.Event;
import eu.amadeos.games.reef.domain.Field;
import eu.amadeos.games.reef.domain.Game;
import eu.amadeos.games.reef.domain.Serpent;

import java.awt.Color;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * What the events look and sound like: bubbles and splinters as particles, point labels, the sounds and
 * the music, and the serpent's pulse, faster the deeper its lowest head swims. Lives on the loop thread.
 */
final class Effects {
    static final Color[] PALETTE = {new Color(255, 255, 255, 210), new Color(0xFF, 0xD0, 0x60),
            new Color(0xFF, 0x8A, 0x4C), new Color(0x9C, 0xF0, 0xFF), new Color(0xF4, 0x8F, 0xD8)};
    private static final int BUBBLE = 0;
    private static final int GOLD = 1;
    private static final int CORAL = 2;
    private static final int GLOW = 3;
    private static final int PINK = 4;
    /** Most point labels at once; a new one replaces the oldest. */
    static final int LABELS = 16;
    static final double LABEL_SECONDS = 0.9;

    private final Particles particles = new Particles(900, PALETTE);
    private final SoundBank sounds = new SoundBank();
    private final Music music = new Music();
    private final Mixer mixer;
    private final RandomGenerator random;
    private double time;
    private double untilAmbient;
    private boolean pulsing;
    // Point labels, in a ring: where, when, and the points.
    final double[] labelX = new double[LABELS];
    final double[] labelY = new double[LABELS];
    final double[] labelTime = new double[LABELS];
    final int[] labelPoints = new int[LABELS];
    private int nextLabel;

    Effects(Mixer mixer, RandomGenerator random) {
        this.mixer = mixer;
        this.random = random;
        mixer.setDrone(sounds.pulse);
        mixer.setDroneVolume(0);
        for (int i = 0; i < LABELS; i++) labelTime[i] = -99;
    }

    double time() {
        return time;
    }

    Particles particles() {
        return particles;
    }

    /** A new game or the title: no bubbles, no labels, no pulse. */
    void clear() {
        particles.clear();
        for (int i = 0; i < LABELS; i++) labelTime[i] = -99;
        quiet();
    }

    void quiet() {
        pulsing = false;
        mixer.setDroneVolume(0);
    }

    /** Bubbles rise, labels float; the pulse follows the lowest head of {@code game} while {@code audible}. */
    void update(double seconds, Game game, boolean audible) {
        time += seconds;
        particles.update(seconds, -60);       // bubbles rise: gravity upwards
        untilAmbient -= seconds;
        if (untilAmbient <= 0) {
            untilAmbient = 0.15 + random.nextDouble() * 0.3;
            double x = random.nextDouble() * Field.WIDTH;
            particles.spawn(x, Field.HEIGHT - 2, (random.nextDouble() - 0.5) * 8, -10, 3 + random.nextDouble() * 2,
                    0.8 + random.nextDouble() * 0.8, random.nextDouble() < 0.5 ? BUBBLE : GLOW);
        }
        pulse(game, audible);
    }

    // --8<-- [start:pulse]
    private void pulse(Game game, boolean audible) {
        boolean on = audible && game != null && game.phase() == Game.Phase.PLAYING && !game.inIntro()
                && !game.serpents().isEmpty();
        if (!on) {
            if (pulsing) quiet();
            return;
        }
        double deepest = 0;
        for (Serpent serpent : game.serpents()) deepest = Math.max(deepest, serpent.chain().y(0));
        // From one beat in half a second at the top to almost three on the sea floor.
        mixer.setDroneRate(1 + 1.3 * Math.max(0, deepest) / Field.ROWS);
        mixer.setDroneVolume(0.35);
        pulsing = true;
    }
    // --8<-- [end:pulse]

    // --8<-- [start:react]
    /** Shows, and if {@code audible} plays, what happened in the last step. */
    void react(List<Event> events, boolean audible) {
        for (Event event : events) {
            switch (event) {
                case Event.Fired fired -> {
                    if (audible) mixer.play(sounds.fire);
                }
                case Event.SegmentHit(double x, double y, boolean head, int points) -> {
                    burst(Field.x(x), Field.y(y), head ? GOLD : BUBBLE, head ? 18 : 10, 60);
                    label(Field.x(x), Field.y(y), points);
                    if (audible) mixer.play(head ? sounds.head : sounds.segment);
                }
                case Event.CoralHit(int col, int row, boolean destroyed) -> {
                    burst(Field.x(col), Field.y(row), CORAL, destroyed ? 10 : 3, destroyed ? 50 : 25);
                    if (audible) mixer.play(destroyed ? sounds.coralGone : sounds.coral);
                }
                case Event.CreatureHit(Creature.Kind kind, double x, double y, int points, boolean gone) -> {
                    burst(Field.x(x), Field.y(y), kind == Creature.Kind.JELLY ? PINK : GOLD, gone ? 24 : 8, 80);
                    if (points > 0) label(Field.x(x), Field.y(y), points);
                    if (audible) mixer.play(gone ? sounds.creature : sounds.jellyHurt);
                }
                case Event.CreatureCame came -> {
                }
                case Event.ClamShot(double x, double y, int points) -> {
                    burst(Field.x(x), Field.y(y), GOLD, 20, 70);
                    label(Field.x(x), Field.y(y), points);
                    if (audible) mixer.play(sounds.clam);
                }
                case Event.Stung(int col, int row) -> {
                    burst(Field.x(col), Field.y(row), PINK, 5, 30);
                    if (audible) mixer.play(sounds.sting);
                }
                case Event.SubLost(double x, double y) -> {
                    burst(Field.x(x), Field.y(y), BUBBLE, 60, 110);
                    burst(Field.x(x), Field.y(y), GOLD, 30, 90);
                    quiet();
                    if (audible) mixer.play(sounds.subLost);
                }
                case Event.Healed healed -> {
                    if (audible) mixer.play(sounds.heal);
                }
                case Event.SubReady ready -> {
                    if (audible) mixer.play(sounds.subReady);
                }
                case Event.WaveStarted(int wave) -> {
                    if (audible && wave == 1) mixer.playMusic(music.start, false);
                }
                case Event.WaveCleared cleared -> {
                    if (audible) mixer.playMusic(music.cleared, false);
                }
                case Event.ExtraSub extra -> {
                    if (audible) mixer.play(sounds.extraSub);
                }
                case Event.GameOver over -> {
                    quiet();
                    if (audible) mixer.playMusic(music.over, false);
                }
            }
        }
    }
    // --8<-- [end:react]

    private void label(double x, double y, int points) {
        labelX[nextLabel] = x;
        labelY[nextLabel] = y;
        labelTime[nextLabel] = time;
        labelPoints[nextLabel] = points;
        nextLabel = (nextLabel + 1) % LABELS;
    }

    /** {@code count} bubbles burst out of {@code x}, {@code y} in all directions. */
    private void burst(double x, double y, int colour, int count, double speed) {
        for (int i = 0; i < count; i++) {
            double angle = random.nextDouble() * 2 * Math.PI;
            double v = speed * (0.2 + random.nextDouble() * 0.8);
            particles.spawn(x, y, Math.cos(angle) * v, Math.sin(angle) * v, 0.3 + random.nextDouble() * 0.5,
                    0.8 + random.nextDouble() * 1.4, random.nextDouble() < 0.3 ? BUBBLE : colour);
        }
    }
}
