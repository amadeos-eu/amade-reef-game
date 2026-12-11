package eu.amadeos.games.reef.ui.game;

import eu.amadeos.gameengine.audio.Sound;
import eu.amadeos.gameengine.audio.Sound.Wave;
import eu.amadeos.gameengine.audio.Tune;

/** The tunes of Reef, written in MML: the start of a game, a cleared wave, the end. */
final class Music {
    /** A game begins: a rolling figure in D minor, like a wave coming in, and up to the octave. */
    final Sound start = Sound.mix(
            Tune.voice(Wave.TRIANGLE, 0.16, "t150 o4 l16 d f a >d< a f d f  e g b- >e< b- g e g | f a >d f d4 r8"),
            Tune.voice(Wave.SQUARE, 0.08, "t150 o3 l8 d r d r c r c r | < b- r > d4 r4"));

    /** A wave cleared: bubbles rising. */
    final Sound cleared = Tune.voice(Wave.TRIANGLE, 0.16, "t200 o5 l32 c e g >c e g >c8");

    /** The end: sinking slowly. */
    final Sound over = Sound.mix(
            Tune.voice(Wave.TRIANGLE, 0.16, "t80 o5 l8 a g f e d4. r8"),
            Tune.voice(Wave.SQUARE, 0.07, "t80 o3 l4 d < a > d2"));
}
