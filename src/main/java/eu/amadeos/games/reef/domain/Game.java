package eu.amadeos.games.reef.domain;

import eu.amadeos.gameengine.random.SeededRandom;
import eu.amadeos.gameengine.tile.Cell;
import eu.amadeos.gameengine.tile.Chain;
import eu.amadeos.gameengine.tile.Direction;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A game of Reef. Plain Java without a clock: {@link #update} advances everything by a step, with what the
 * player wants in that step, and the {@link #events()} tell what happened in it.
 *
 * <p>The sub at the bottom shoots up into a reef of corals. Sea serpents, chains of segments, wind down
 * through it; every segment shot becomes a coral, and what is behind it swims on as a serpent of its own.
 * A wave is over when no segment is left. Chance (the reef, where the creatures come from) comes from a
 * {@link SeededRandom} made from the seed, so a test can play the same game twice.
 */
public final class Game {
    /** The sub swims; the sub is lost and the next waits; the last sub is lost. */
    public enum Phase { PLAYING, WAITING, OVER }

    private final long seed;
    private final SeededRandom random;
    private final Difficulty difficulty;
    private final Reef reef;
    private final List<Serpent> serpents = new ArrayList<>();
    private final List<Shot> shots = new ArrayList<>();
    private final List<Creature> creatures = new ArrayList<>();
    private final List<Event> events = new ArrayList<>();
    private Sub sub;
    private Clam clam;
    private Phase phase = Phase.PLAYING;
    private int score;
    private int lives;
    private int nextExtraSub = Field.EXTRA_SUB_EVERY;
    private int wave;
    private double time;
    private double intro;
    private double waveBreak;
    private double respawn;
    private double doubleShot;
    private double untilCrab;
    private double untilJelly;
    private double untilRay;
    private double untilClam;
    private double untilReinforcement;

    public Game(long seed) {
        this(seed, Difficulty.NORMAL);
    }

    public Game(long seed, Difficulty difficulty) {
        this.seed = seed;
        this.random = new SeededRandom(seed);
        this.difficulty = difficulty;
        this.lives = difficulty.lives;
        this.reef = Reef.scattered(random, Field.START_CORALS, Field.START_FLOOR_CORALS);
        this.sub = new Sub(Field.COLUMNS / 2.0, Field.ROWS - 1);
        clearFloorAroundSub();
        untilCrab = 4 * difficulty.calm;
        untilJelly = 3 * difficulty.calm;
        untilRay = 10 * difficulty.calm;
        untilClam = 15;
        startWave(1);
    }

    // --8<-- [start:update]
    /** One step of {@code seconds}: the sub moves and fires, the serpents swim, shots hit, creatures roam. */
    public void update(double seconds, Steering steering) {
        events.clear();
        time += seconds;
        doubleShot = Math.max(0, doubleShot - seconds);
        if (sub != null) {
            sub.move(steering, seconds, reef);
            if (steering.fire()) fire();
        }
        boolean frozen = phase == Phase.WAITING;
        if (intro > 0) intro -= seconds;
        else if (!frozen) swim(seconds);
        moveShots(seconds);
        if (!frozen) {
            roam(seconds);
            comeAlong(seconds);
            clams(seconds);
        }
        touchSub();
        waitForSub(seconds);
        nextWave(seconds);
    }
    // --8<-- [end:update]

    /** One shot in the water at a time, two with the pearl's double shot. */
    private void fire() {
        if (shots.size() >= (doubleShot > 0 ? 2 : 1)) return;
        Shot shot = new Shot(sub.x(), sub.nozzleY());
        shots.add(shot);
        events.add(new Event.Fired(shot.x(), shot.y()));
    }

    // --8<-- [start:swim]
    private void swim(double seconds) {
        double distance = Field.SERPENT_SPEED * difficulty.pace * Field.pace(wave) * seconds;
        for (Serpent serpent : serpents) serpent.swim(distance);
        if (phase != Phase.PLAYING) return;
        // A head down on the sea floor: now and then another comes in from the side.
        boolean onFloor = serpents.stream().anyMatch(Serpent::onFloor);
        if (!onFloor) return;
        untilReinforcement -= seconds;
        if (untilReinforcement > 0) return;
        untilReinforcement = Field.REINFORCE_SECONDS * difficulty.calm;
        if (serpents.size() >= Field.MAX_SERPENTS) return;
        boolean fromLeft = random.nextBoolean();
        Cell start = new Cell(fromLeft ? -1 : Field.COLUMNS, Field.FLOOR_TOP);
        serpents.add(new Serpent(Chain.line(start, fromLeft ? Direction.LEFT : Direction.RIGHT, 1),
                fromLeft ? 1 : -1, reef));
    }
    // --8<-- [end:swim]

    // --8<-- [start:shots]
    /**
     * A shot is fast, almost half a cell in one step at 120 steps a second. So it looks along the way it
     * went, a quarter of a cell at a time, and hits the first thing there: a creature, a segment, the clam
     * or a coral.
     */
    private void moveShots(double seconds) {
        for (Shot shot : shots) {
            shot.move(seconds);
            for (double y = shot.previousY(); y >= shot.y() - 1e-9; y -= 0.25) {
                if (hitAt(shot.x(), y)) {
                    shot.spend();
                    break;
                }
            }
        }
        shots.removeIf(Shot::gone);
    }
    // --8<-- [end:shots]

    private boolean hitAt(double x, double y) {
        for (Creature creature : creatures) {
            double r = radius(creature.kind());
            double dx = creature.x() - x;
            double dy = creature.y() - y;
            if (dx * dx + dy * dy <= r * r) {
                hitCreature(creature);
                return true;
            }
        }
        for (Serpent serpent : serpents) {
            int index = serpent.chain().segmentNear(x, y, Field.SEGMENT_RADIUS);
            if (index >= 0) {
                hitSegment(serpent, index);
                return true;
            }
        }
        int col = (int) Math.round(x);
        int row = (int) Math.round(y);
        if (clam != null && clam.col() == col && clam.row() == row) {
            clam = null;
            doubleShot = Field.DOUBLE_SHOT;
            addPoints(Field.CLAM_POINTS);
            events.add(new Event.ClamShot(col, row, Field.CLAM_POINTS));
            return true;
        }
        if (reef.has(col, row)) {
            boolean gone = reef.hit(col, row);
            if (gone) addPoints(Field.CORAL_POINTS);
            events.add(new Event.CoralHit(col, row, gone));
            return true;
        }
        return false;
    }

    static double radius(Creature.Kind kind) {
        return switch (kind) {
            case CRAB -> 0.8;
            case JELLY -> 0.7;
            case RAY -> 0.9;
        };
    }

    // --8<-- [start:hit]
    /**
     * The segment becomes a coral where it is drawn, and the serpent splits there: the front swims on, the
     * back becomes a serpent of its own with a new head.
     */
    private void hitSegment(Serpent serpent, int index) {
        Chain chain = serpent.chain();
        boolean head = index == 0;
        double x = chain.x(index);
        double y = chain.y(index);
        Cell place = chain.nearest(index);
        Serpent back = serpent.splitAt(index);
        if (back != null) serpents.add(back);
        if (!serpent.alive()) serpents.remove(serpent);
        if (!nearSub(place.col(), place.row())) reef.grow(place.col(), place.row());
        int points = head ? Field.HEAD_POINTS : Field.SEGMENT_POINTS;
        addPoints(points);
        events.add(new Event.SegmentHit(x, y, head, points));
    }
    // --8<-- [end:hit]

    private void hitCreature(Creature creature) {
        int points = 0;
        boolean gone = true;
        switch (creature.kind()) {
            case CRAB -> {
                double d = sub == null ? 99 : Math.hypot(creature.x() - sub.x(), creature.y() - sub.y());
                points = Field.CRAB_POINTS[d < 3 ? 0 : d < 6 ? 1 : 2];
            }
            case JELLY -> {
                // The first hit makes it sink twice as fast; the second takes it.
                if (creature.hit() < 2) {
                    creature.speedUp(2);
                    gone = false;
                } else {
                    points = Field.JELLY_POINTS;
                }
            }
            case RAY -> points = Field.RAY_POINTS;
        }
        if (gone) creatures.remove(creature);
        addPoints(points);
        events.add(new Event.CreatureHit(creature.kind(), creature.x(), creature.y(), points, gone));
    }

    // --8<-- [start:roam]
    /** The crab zigzags over the sea floor and eats corals, the jellyfish sinks and leaves corals, the ray stings them. */
    private void roam(double seconds) {
        for (Creature c : creatures) {
            int row = (int) Math.round(c.y());
            c.move(seconds);
            int col = (int) Math.round(c.x());
            int nowRow = (int) Math.round(c.y());
            switch (c.kind()) {
                case CRAB -> {
                    if ((c.y() < Field.FLOOR_TOP && c.vy() < 0) || (c.y() > Field.ROWS - 1 && c.vy() > 0)) c.bounceY();
                    reef.remove(col, nowRow);
                }
                case JELLY -> {
                    if (nowRow != row && nowRow >= 1 && nowRow < Field.ROWS - 1 && random.nextDouble() < Field.JELLY_DROPS
                            && !nearSub(col, nowRow)) {
                        reef.grow(col, nowRow);
                    }
                }
                case RAY -> {
                    if (reef.sting(col, nowRow)) events.add(new Event.Stung(col, nowRow));
                }
            }
        }
        creatures.removeIf(Creature::left);
    }
    // --8<-- [end:roam]

    /** The creatures' turns: each comes after a wait of its own, one of a kind at a time. */
    private void comeAlong(double seconds) {
        if (phase != Phase.PLAYING || intro > 0) return;
        double pace = difficulty.pace * Field.pace(wave);
        untilCrab -= seconds;
        if (untilCrab <= 0 && !present(Creature.Kind.CRAB)) {
            untilCrab = (4 + random.nextDouble() * 6) * difficulty.calm;
            boolean fromLeft = random.nextBoolean();
            double y = Field.FLOOR_TOP + random.nextInt(Field.FLOOR_ROWS);
            add(new Creature(Creature.Kind.CRAB, fromLeft ? -1 : Field.COLUMNS, y,
                    (fromLeft ? 1 : -1) * Field.CRAB_SPEED_X * pace,
                    (random.nextBoolean() ? 1 : -1) * Field.CRAB_SPEED_Y * pace));
        }
        untilJelly -= seconds;
        if (wave >= 2 && untilJelly <= 0 && !present(Creature.Kind.JELLY)
                && reef.onFloor() < Field.JELLY_WHEN_FLOOR_CORALS_BELOW) {
            untilJelly = (5 + random.nextDouble() * 5) * difficulty.calm;
            add(new Creature(Creature.Kind.JELLY, random.nextInt(Field.COLUMNS), -1, 0, Field.JELLY_SPEED * pace));
        }
        untilRay -= seconds;
        if (wave >= difficulty.firstRayWave && untilRay <= 0 && !present(Creature.Kind.RAY)) {
            untilRay = (12 + random.nextDouble() * 8) * difficulty.calm;
            boolean fromLeft = random.nextBoolean();
            double y = Field.RAY_TOP + random.nextInt(Field.RAY_BOTTOM - Field.RAY_TOP + 1);
            add(new Creature(Creature.Kind.RAY, fromLeft ? -1 : Field.COLUMNS, y,
                    (fromLeft ? 1 : -1) * Field.RAY_SPEED * pace, 0));
        }
    }

    private void add(Creature creature) {
        creatures.add(creature);
        events.add(new Event.CreatureCame(creature.kind()));
    }

    private boolean present(Creature.Kind kind) {
        for (Creature c : creatures) if (c.kind() == kind) return true;
        return false;
    }

    /** Now and then a pearl clam lies on the sea floor for a few seconds. */
    private void clams(double seconds) {
        if (clam != null && time > clam.until()) clam = null;
        if (clam != null || phase != Phase.PLAYING) return;
        untilClam -= seconds;
        if (untilClam > 0) return;
        untilClam = 18 + random.nextDouble() * 12;
        for (int tries = 0; tries < 20; tries++) {
            int col = random.nextInt(Field.COLUMNS);
            int row = Field.FLOOR_TOP + 1 + random.nextInt(Field.FLOOR_ROWS - 1);
            if (!reef.has(col, row) && !nearSub(col, row)) {
                clam = new Clam(col, row, time + Field.CLAM_SECONDS);
                return;
            }
        }
    }

    /** A serpent's segment or a crab or jellyfish touching the sub takes it. */
    private void touchSub() {
        if (sub == null) return;
        for (Serpent serpent : serpents) {
            if (serpent.chain().segmentNear(sub.x(), sub.y(), Field.SUB_RADIUS + 0.4) >= 0) {
                loseSub();
                return;
            }
        }
        for (Creature c : creatures) {
            if (c.kind() == Creature.Kind.RAY) continue;
            if (Math.hypot(c.x() - sub.x(), c.y() - sub.y()) < Field.SUB_RADIUS + 0.45) {
                loseSub();
                return;
            }
        }
    }

    private boolean nearSub(int col, int row) {
        return sub != null && Math.abs(col - sub.x()) < 1.5 && Math.abs(row - sub.y()) < 1.5;
    }

    private void addPoints(int points) {
        if (phase == Phase.OVER || points == 0) return;    // the demo's serpents may be shot after the end
        score += points;
        while (score >= nextExtraSub) {
            nextExtraSub += Field.EXTRA_SUB_EVERY;
            if (lives < Field.MAX_LIVES) {
                lives++;
                events.add(new Event.ExtraSub(lives));
            }
        }
    }

    private void loseSub() {
        events.add(new Event.SubLost(sub.x(), sub.y()));
        sub = null;
        shots.clear();
        doubleShot = 0;
        lives--;
        if (lives == 0) {
            phase = Phase.OVER;
            events.add(new Event.GameOver(new GameResult(score, wave, difficulty)));
        } else {
            phase = Phase.WAITING;
            respawn = Field.RESPAWN_SECONDS;
        }
    }

    // --8<-- [start:respawn]
    /**
     * After the wait the reef heals, a few points for each coral, the serpents start again from the top with
     * the segments they had left, and a new sub comes.
     */
    private void waitForSub(double seconds) {
        if (phase != Phase.WAITING) return;
        respawn -= seconds;
        if (respawn > 0) return;
        int healed = reef.heal();
        if (healed > 0) {
            addPoints(healed * Field.HEAL_POINTS);
            events.add(new Event.Healed(healed, healed * Field.HEAL_POINTS));
        }
        List<Serpent> left = new ArrayList<>(serpents);
        serpents.clear();
        for (int i = 0; i < left.size(); i++) {
            int col = Math.floorMod(4 + i * 7 + random.nextInt(3), Field.COLUMNS);
            serpents.add(Serpent.entering(col, left.get(i).chain().length(), random.nextBoolean() ? 1 : -1, reef));
        }
        creatures.clear();
        clam = null;
        sub = new Sub(Field.COLUMNS / 2.0, Field.ROWS - 1);
        clearFloorAroundSub();
        phase = Phase.PLAYING;
        intro = 0.8;
        untilReinforcement = Field.REINFORCE_SECONDS * difficulty.calm;
        events.add(new Event.SubReady(sub.x(), sub.y()));
    }
    // --8<-- [end:respawn]

    /** A new sub never starts inside a coral. */
    private void clearFloorAroundSub() {
        int col = (int) Math.round(sub.x());
        for (int c = col - 1; c <= col + 1; c++) {
            for (int r = Field.ROWS - 2; r < Field.ROWS; r++) reef.remove(c, r);
        }
    }

    private void nextWave(double seconds) {
        if (!serpents.isEmpty() || phase == Phase.OVER) return;
        if (waveBreak == 0) events.add(new Event.WaveCleared(wave));
        waveBreak += seconds;
        if (waveBreak >= 1.2) startWave(wave + 1);
    }

    // --8<-- [start:wave]
    /** One serpent, shorter each wave, and as many single heads as it lost segments, all coming in at the top. */
    private void startWave(int number) {
        wave = number;
        waveBreak = 0;
        intro = Field.WAVE_INTRO;
        untilReinforcement = Field.REINFORCE_SECONDS * difficulty.calm;
        int heads = Field.extraHeads(number);
        int across = random.nextBoolean() ? 1 : -1;
        serpents.add(Serpent.entering(4 + random.nextInt(Field.COLUMNS - 8), Field.SERPENT_LENGTH - heads, across, reef));
        for (int i = 0; i < heads; i++) {
            serpents.add(Serpent.entering(random.nextInt(Field.COLUMNS), 1, random.nextBoolean() ? 1 : -1, reef));
        }
        events.add(new Event.WaveStarted(number));
    }
    // --8<-- [end:wave]

    // ---- read only, for the painter and the tests -------------------------------------------------

    public long seed() {
        return seed;
    }

    public Difficulty difficulty() {
        return difficulty;
    }

    public Reef reef() {
        return reef;
    }

    public List<Serpent> serpents() {
        return Collections.unmodifiableList(serpents);
    }

    public List<Shot> shots() {
        return Collections.unmodifiableList(shots);
    }

    public List<Creature> creatures() {
        return Collections.unmodifiableList(creatures);
    }

    /** The clam on the sea floor, or {@code null}. */
    public Clam clam() {
        return clam;
    }

    /** The sub, or {@code null} while there is none. */
    public Sub sub() {
        return sub;
    }

    public Phase phase() {
        return phase;
    }

    public int score() {
        return score;
    }

    /** Subs left, counting the one in the water. */
    public int lives() {
        return lives;
    }

    public int wave() {
        return wave;
    }

    public double time() {
        return time;
    }

    /** True while the wave's number is shown and the serpents wait. */
    public boolean inIntro() {
        return intro > 0;
    }

    /** Seconds of double shot left. */
    public double doubleShot() {
        return doubleShot;
    }

    /** Segments of all serpents. */
    public int segments() {
        int n = 0;
        for (Serpent s : serpents) n += s.chain().length();
        return n;
    }

    /** What happened in the last step. */
    public List<Event> events() {
        return Collections.unmodifiableList(events);
    }

    // ---- for tests ----------------------------------------------------------------------------------

    void skipIntro() {
        intro = 0;
    }

    void putScore(int score) {
        this.score = score;
    }

    /** Replaces the serpents, e.g. with one placed for a test. */
    void putSerpents(List<Serpent> list) {
        serpents.clear();
        serpents.addAll(list);
    }

    void putCreature(Creature creature) {
        creatures.add(creature);
    }

    void putClam(Clam clam) {
        this.clam = clam;
    }

    /** Holds back every creature and clam for a long while. */
    void calmDown() {
        untilCrab = untilJelly = untilRay = untilClam = 1e9;
    }

    void moveSub(double x, double y) {
        sub = new Sub(x, y);
    }
}
