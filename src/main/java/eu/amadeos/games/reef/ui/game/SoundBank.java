package eu.amadeos.games.reef.ui.game;

import eu.amadeos.gameengine.audio.Sound;
import eu.amadeos.gameengine.audio.Sound.Wave;
import eu.amadeos.gameengine.random.SeededRandom;

/** The sounds of Reef, made once at start: bubbles, pops and plops from tones and filtered noise. */
final class SoundBank {
    // --8<-- [start:sounds]
    /** A shot: a short rising bubble. */
    final Sound fire = Sound.tone(Wave.TRIANGLE, 500, 1300, 0.06, 0.16);
    /** A segment pops; a head pops higher, with a second blip. */
    final Sound segment = Sound.tone(Wave.SQUARE, 900, 260, 0.07, 0.09).then(gurgle(0.08, 0.3));
    final Sound head = Sound.tone(Wave.SQUARE, 1400, 500, 0.06, 0.1).then(Sound.tone(Wave.SQUARE, 1100, 1800, 0.05, 0.08));
    /** A coral takes a hit: a dull tick; when it breaks, a crunch. */
    final Sound coral = gurgle(0.03, 0.25);
    final Sound coralGone = gurgle(0.09, 0.4);
    final Sound creature = Sound.tone(Wave.TRIANGLE, 300, 1200, 0.12, 0.18).then(gurgle(0.12, 0.35));
    final Sound jellyHurt = Sound.tone(Wave.TRIANGLE, 700, 400, 0.1, 0.14);
    final Sound sting = Sound.tone(Wave.TRIANGLE, 1600, 1500, 0.04, 0.05);
    final Sound clam = arpeggio(988, 1319, 1568, 1976);
    final Sound subLost = gurgle(0.9, 0.6).then(Sound.tone(Wave.TRIANGLE, 300, 70, 0.5, 0.25));
    final Sound subReady = Sound.tone(Wave.TRIANGLE, 330, 660, 0.16, 0.18);
    final Sound heal = Sound.tone(Wave.TRIANGLE, 880, 880, 0.03, 0.08);
    final Sound extraSub = arpeggio(784, 988, 1175, 1568);
    /** The serpent's pulse under the game: one low beat, looped as the drone, faster the deeper it swims. */
    final Sound pulse = Sound.tone(Wave.TRIANGLE, 110, 70, 0.12, 0.5).then(silence(0.38));
    // --8<-- [end:sounds]

    /** Water noise, low and soft: a random walk filtered to a gurgle, fading out. */
    static Sound gurgle(double seconds, double volume) {
        int n = (int) Math.round(seconds * Sound.RATE);
        SeededRandom random = new SeededRandom(n);
        short[] samples = new short[n];
        double value = 0;
        double phase = 0;
        for (int i = 0; i < n; i++) {
            value += 0.08 * ((random.nextDouble() * 2 - 1) - value);
            phase += 2 * Math.PI * (180 + 120 * value) / Sound.RATE;
            double fade = 1 - (double) i / n;
            samples[i] = (short) (Math.sin(phase) * (0.6 + 0.4 * value) * fade * volume * Short.MAX_VALUE);
        }
        return Sound.of(samples);
    }

    private static Sound arpeggio(double... hz) {
        Sound s = Sound.tone(Wave.SQUARE, hz[0], hz[0], 0.06, 0.1);
        for (int i = 1; i < hz.length; i++) s = s.then(Sound.tone(Wave.SQUARE, hz[i], hz[i], 0.06, 0.1));
        return s;
    }

    private static Sound silence(double seconds) {
        return Sound.of(new short[(int) Math.round(seconds * Sound.RATE)]);
    }
}
