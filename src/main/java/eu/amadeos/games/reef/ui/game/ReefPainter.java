package eu.amadeos.games.reef.ui.game;

import eu.amadeos.gameengine.sprite.Sprite;
import eu.amadeos.gameengine.tile.Chain;
import eu.amadeos.games.reef.domain.Clam;
import eu.amadeos.games.reef.domain.Creature;
import eu.amadeos.games.reef.domain.Field;
import eu.amadeos.games.reef.domain.Game;
import eu.amadeos.games.reef.domain.Reef;
import eu.amadeos.games.reef.domain.Serpent;
import eu.amadeos.games.reef.domain.Shot;
import eu.amadeos.games.reef.domain.Sub;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.Random;
import java.util.function.Consumer;

/**
 * Draws the world in logical coordinates (336 × 400): the water, the corals, the serpents, the creatures,
 * the sub and its shots. Every figure is a {@link Sprite} drawn once by {@link Figures} at the size of the
 * screen and then only copied; the water is one opaque sprite. The light look is a sunlit shallow reef,
 * the dark look the reef at night, where everything glows.
 */
final class ReefPainter {
    /** The wave colours repeat after four waves. */
    static final int PALETTES = Figures.CORAL.length;

    private final Figures figures;
    private final boolean dark;
    private final Sprite water;
    // --8<-- [start:sprites]
    private final Sprite[][][] corals = new Sprite[PALETTES][Field.CORAL_STRENGTH + 1][2];
    private final Sprite[] bodies = new Sprite[PALETTES];
    private final Sprite[][] heads = new Sprite[PALETTES][2];
    // --8<-- [end:sprites]
    private final Sprite[] subs = new Sprite[2];
    private final Sprite[] crabs = new Sprite[2];
    private final Sprite[][] jellies = new Sprite[2][2];
    private final Sprite[][] rays = new Sprite[2][2];
    private final Sprite[] clams = new Sprite[2];
    private final Line2D.Double line = new Line2D.Double();
    private final BasicStroke shotStroke = new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    private final Color shotColour;

    ReefPainter(boolean dark) {
        this.dark = dark;
        this.figures = new Figures(dark);
        water = Sprite.drawn(Field.WIDTH, Field.HEIGHT, (g, w, h) -> water(g)).opaque();
        for (int p = 0; p < PALETTES; p++) {
            int palette = p;
            for (int s = 1; s <= Field.CORAL_STRENGTH; s++) {
                int strength = s;
                corals[p][s][0] = sprite(2, g -> figures.coral(g, palette, strength, false));
                corals[p][s][1] = sprite(2, g -> figures.coral(g, palette, strength, true));
            }
            bodies[p] = sprite(2, g -> figures.segment(g, palette, false, 1));
            heads[p][0] = sprite(2, g -> figures.segment(g, palette, true, -1));
            heads[p][1] = sprite(2, g -> figures.segment(g, palette, true, 1));
        }
        subs[0] = sprite(3, g -> figures.sub(g, false));
        subs[1] = sprite(3, g -> figures.sub(g, true));
        for (int i = 0; i < 2; i++) {
            int frame = i;
            crabs[i] = sprite(3, g -> figures.crab(g, frame));
            jellies[i][0] = sprite(3, g -> figures.jelly(g, frame, false));
            jellies[i][1] = sprite(3, g -> figures.jelly(g, frame, true));
            rays[0][i] = sprite(3, g -> figures.ray(g, -1, frame));
            rays[1][i] = sprite(3, g -> figures.ray(g, 1, frame));
            clams[i] = sprite(2, g -> figures.clam(g, frame == 1));
        }
        shotColour = dark ? new Color(0xC8, 0xFA, 0xFF) : Color.WHITE;
    }

    /** A sprite {@code cells} wide and high around its centre, drawn by {@code draw} in design units, 24 to a cell. */
    private static Sprite sprite(double cells, Consumer<Graphics2D> draw) {
        double size = cells * Field.CELL;
        return Sprite.drawn(size, size, (g, w, h) -> {
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g.scale(w / (cells * 24), h / (cells * 24));
            g.translate(cells * 12, cells * 12);
            draw.accept(g);
        });
    }

    private static void at(Graphics2D g, Sprite sprite, double x, double y) {
        sprite.draw(g, x - sprite.width() / 2, y - sprite.height() / 2);
    }

    static int palette(int wave) {
        return Math.floorMod(wave - 1, PALETTES);
    }

    // --8<-- [start:paint]
    /** @param alpha how far the time is between the last two update steps, 0 to 1 */
    void paint(Graphics2D g, Game game, Effects effects, double alpha) {
        water.draw(g, 0, 0);
        int palette = palette(game.wave());
        Reef reef = game.reef();
        for (int c = 0; c < Field.COLUMNS; c++) {
            for (int r = 0; r < Field.ROWS; r++) {
                int strength = reef.strength(c, r);
                if (strength > 0) at(g, corals[palette][strength][reef.stinging(c, r) ? 1 : 0], Field.x(c), Field.y(r));
            }
        }
        Clam clam = game.clam();
        if (clam != null) {
            boolean open = (int) (effects.time() * 2.5) % 2 == 0;
            at(g, clams[open ? 1 : 0], Field.x(clam.col()), Field.y(clam.row()));
        }
        for (Serpent serpent : game.serpents()) {
            Chain chain = serpent.chain();
            // Tail first, so the head lies on top of its neck.
            for (int i = chain.length() - 1; i >= 0; i--) {
                double y = chain.y(i);
                if (y < -1) continue;
                Sprite s = i == 0 ? heads[palette][serpent.across() > 0 ? 1 : 0] : bodies[palette];
                at(g, s, Field.x(chain.x(i)), Field.y(y));
            }
        }
        int frame = (int) (effects.time() * 6) % 2;
        for (Creature c : game.creatures()) {
            double x = Field.x(c.previousX() + (c.x() - c.previousX()) * alpha);
            double y = Field.y(c.previousY() + (c.y() - c.previousY()) * alpha);
            Sprite s = switch (c.kind()) {
                case CRAB -> crabs[frame];
                case JELLY -> jellies[(int) (c.age() * 3) % 2][c.hits() > 0 ? 1 : 0];
                case RAY -> rays[c.vx() > 0 ? 1 : 0][(int) (c.age() * 3) % 2];
            };
            at(g, s, x, y);
        }
        shots(g, game);
        Sub sub = game.sub();
        if (sub != null) {
            double x = sub.previousX() + (sub.x() - sub.previousX()) * alpha;
            double y = sub.previousY() + (sub.y() - sub.previousY()) * alpha;
            at(g, subs[game.doubleShot() > 0 ? 1 : 0], Field.x(x), Field.y(y));
        }
        effects.particles().render(g, alpha);
    }
    // --8<-- [end:paint]

    private void shots(Graphics2D g, Game game) {
        Object smoothing = g.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setStroke(shotStroke);
        g.setColor(shotColour);
        for (Shot shot : game.shots()) {
            double x = Field.x(shot.x());
            double y = Field.y(shot.y());
            line.setLine(x, y, x, y + 8);
            g.draw(line);
        }
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, smoothing);
    }

    // --8<-- [start:water]
    /** The water from the surface down, light falling in (or plankton at night), and the sandy sea floor. */
    private void water(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        double top = Field.TOP;
        double w = Field.WIDTH;
        double h = Field.HEIGHT;
        g.setColor(dark ? new Color(0x06, 0x14, 0x22) : new Color(0x15, 0x5E, 0x78));
        g.fill(new Rectangle2D.Double(0, 0, w, top));
        Color surface = dark ? new Color(0x0A, 0x22, 0x3A) : new Color(0x86, 0xDC, 0xE6);
        Color deep = dark ? new Color(0x03, 0x0D, 0x18) : new Color(0x22, 0x8C, 0xA8);
        g.setPaint(new GradientPaint(0f, (float) top, surface, 0f, (float) h, deep));
        g.fill(new Rectangle2D.Double(0, top, w, h - top));
        Random random = new Random(7);
        if (!dark) {
            for (int i = 0; i < 5; i++) {
                double x0 = 20 + i * 70;
                Path2D ray = new Path2D.Double();
                ray.moveTo(x0, top);
                ray.lineTo(x0 + 22, top);
                ray.lineTo(x0 + 130, h);
                ray.lineTo(x0 + 60, h);
                ray.closePath();
                g.setPaint(new GradientPaint(0f, (float) top, new Color(255, 255, 255, 46), 0f, (float) h,
                        new Color(255, 255, 255, 0)));
                g.fill(ray);
            }
        } else {
            for (int i = 0; i < 110; i++) {
                double s = 0.6 + random.nextDouble();
                g.setColor(new Color(0x9C, 0xF0, 0xFF, 40 + random.nextInt(110)));
                g.fill(new Ellipse2D.Double(random.nextDouble() * w, top + random.nextDouble() * (h - top), s, s));
            }
        }
        double floor = Field.y(Field.FLOOR_TOP - 0.5);
        g.setColor(dark ? new Color(0x1C, 0x2A, 0x33, 150) : new Color(0xF2, 0xE2, 0xB4, 120));
        g.fill(new Rectangle2D.Double(0, floor, w, h - floor));
        g.setStroke(new BasicStroke(0.7f));
        g.setColor(dark ? new Color(0x5C, 0xE1, 0xE6, 60) : new Color(255, 255, 255, 120));
        for (int i = 0; i < 5; i++) {
            Path2D ripple = new Path2D.Double();
            double y = floor + 9 + i * 14;
            ripple.moveTo(0, y);
            for (double x = 0; x <= w; x += 16) {
                ripple.quadTo(x + 4, y - 2.5, x + 8, y);
                ripple.quadTo(x + 12, y + 2.5, x + 16, y);
            }
            g.draw(ripple);
        }
        g.setStroke(new BasicStroke(0.6f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1f, new float[]{3, 3}, 0));
        g.setColor(dark ? new Color(0x5C, 0xE1, 0xE6, 70) : new Color(255, 255, 255, 140));
        g.draw(new Line2D.Double(0, floor, w, floor));
    }
    // --8<-- [end:water]

    /** For the title screen and the screenshots: the figures themselves. */
    Figures figures() {
        return figures;
    }

    /** A small sub for the subs left, beside the score. */
    Sprite smallSub() {
        return Sprite.drawn(14, 14, (g, w, h) -> {
            g.scale(w / 48, h / 48);
            g.translate(24, 30);
            figures.sub(g, false);
        });
    }
}
