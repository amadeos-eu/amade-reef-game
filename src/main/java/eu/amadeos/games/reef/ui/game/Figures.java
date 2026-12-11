package eu.amadeos.games.reef.ui.game;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.QuadCurve2D;
import java.awt.geom.RoundRectangle2D;

/**
 * The pictures of Reef, all drawn in code. Each draws around (0, 0) in design units, 24 to a cell; the
 * painter makes sprites of them once, at the size of the screen. In the dark look everything glows.
 */
final class Figures {
    /** The colours of the corals and of the serpent, one pair for each wave, again after the fourth. */
    static final Color[] CORAL = {new Color(0xF5, 0xA6, 0x3C), new Color(0xF2, 0x7A, 0x5A),
            new Color(0xE8, 0x5D, 0x9A), new Color(0x6F, 0xD0, 0x8C)};
    static final Color[] SERPENT = {new Color(0x2F, 0xB8, 0x7A), new Color(0x3A, 0x9B, 0xE0),
            new Color(0xE0, 0xB0, 0x2E), new Color(0xD8, 0x5A, 0x3C)};
    static final Color ANEMONE = new Color(0xA8, 0x5C, 0xE8);
    static final Color FIN = new Color(0xFF, 0x8A, 0x4C);

    private final boolean dark;

    Figures(boolean dark) {
        this.dark = dark;
    }

    boolean dark() {
        return dark;
    }

    private void glow(Graphics2D g, double cx, double cy, double r, Color c, int alpha) {
        if (!dark) return;
        g.setPaint(new RadialGradientPaint((float) cx, (float) cy, (float) r, new float[]{0f, 1f},
                new Color[]{new Color(c.getRed(), c.getGreen(), c.getBlue(), alpha),
                        new Color(c.getRed(), c.getGreen(), c.getBlue(), 0)}));
        g.fill(new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r));
    }

    // --8<-- [start:coral]
    /** A coral knob: three bulbs on a stem, smaller with every hit; or a stinging anemone. */
    void coral(Graphics2D g, int palette, int strength, boolean stinging) {
        double s = 0.4 + 0.15 * strength;
        Color base = stinging ? ANEMONE : CORAL[palette];
        glow(g, 0, 0, 16, base, 90);
        if (stinging) {
            g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            for (int i = 0; i < 7; i++) {
                double a = Math.PI * (1.1 + i * 0.8 / 6);
                double len = 9 * s;
                g.setColor(base.brighter());
                g.draw(new QuadCurve2D.Double(0, 4, Math.cos(a) * len * 0.5 + 2, 4 + Math.sin(a) * len * 0.8,
                        Math.cos(a) * len, 4 + Math.sin(a) * len * 1.2));
                g.setColor(new Color(0xFF, 0xD3, 0xF4));
                g.fill(new Ellipse2D.Double(Math.cos(a) * len - 1.6, 4 + Math.sin(a) * len * 1.2 - 1.6, 3.2, 3.2));
            }
            g.setColor(base.darker());
            g.fill(new RoundRectangle2D.Double(-6 * s, 2, 12 * s, 8, 4, 4));
            g.setStroke(new BasicStroke(1f));
            return;
        }
        double[][] bulbs = {{-5, 1, 7}, {5, 0, 6.5}, {0, -5, 7.5}};
        g.setColor(base.darker());
        g.fill(new RoundRectangle2D.Double(-3 * s, 0, 6 * s, 9 * s, 3, 3));
        for (double[] b : bulbs) {
            double r = b[2] * s;
            double bx = b[0] * s;
            double by = b[1] * s;
            g.setPaint(new RadialGradientPaint((float) (bx - r * 0.35), (float) (by - r * 0.4), (float) (r * 1.3),
                    new float[]{0f, 1f}, new Color[]{base.brighter(), base.darker()}));
            g.fill(new Ellipse2D.Double(bx - r, by - r, 2 * r, 2 * r));
        }
        g.setColor(new Color(255, 255, 255, dark ? 90 : 150));
        g.fill(new Ellipse2D.Double(-2 * s, -9 * s, 3 * s, 3 * s));
        g.fill(new Ellipse2D.Double(-8 * s, -3 * s, 2.5 * s, 2.5 * s));
    }
    // --8<-- [end:coral]

    // --8<-- [start:segment]
    /** A segment of the serpent; the head looks {@code facing} (+1 right, -1 left) and has eyes and whiskers. */
    void segment(Graphics2D g, int palette, boolean head, int facing) {
        Color a = SERPENT[palette];
        double r = head ? 12 : 10.5;
        glow(g, 0, 0, 20, a, 80);
        if (!head) {
            g.setColor(FIN);
            Path2D f = new Path2D.Double();
            f.moveTo(-6, -7);
            f.lineTo(-facing * 2, -14);
            f.lineTo(6, -7);
            f.closePath();
            g.fill(f);
        }
        g.setPaint(new RadialGradientPaint(-3f, -4f, (float) (r * 1.3), new float[]{0f, 0.7f, 1f},
                new Color[]{a.brighter().brighter(), a, a.darker().darker()}));
        g.fill(new Ellipse2D.Double(-r, -r, 2 * r, 2 * r));
        g.setColor(new Color(0xFF, 0xF1, 0xC2, 200));
        g.fill(new Arc2D.Double(-r * 0.8, -r * 0.2, r * 1.6, r * 1.1, 200, 140, Arc2D.CHORD));
        g.setColor(new Color(0, 0, 0, 55));
        g.setStroke(new BasicStroke(1.1f));
        for (int k = -1; k <= 1; k++) g.draw(new Arc2D.Double(-4 + k * 5, -7, 8, 7, 200, 140, Arc2D.OPEN));
        if (head) {
            double ex = facing * 4;
            for (int e = -1; e <= 1; e += 2) {
                g.setColor(Color.WHITE);
                g.fill(new Ellipse2D.Double(ex - 4 + e * 3.5, -7, 7, 7));
                g.setColor(new Color(0x14, 0x1A, 0x22));
                g.fill(new Ellipse2D.Double(ex - 2 + e * 3.5 + facing * 1.2, -5, 3.6, 3.6));
            }
            g.setColor(FIN);
            g.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new QuadCurve2D.Double(facing * 9, 3, facing * 15, 4, facing * 16, 10));
            g.draw(new QuadCurve2D.Double(facing * 9, 5, facing * 13, 9, facing * 12, 14));
            Path2D crest = new Path2D.Double();
            crest.moveTo(-7, -9);
            crest.lineTo(-3, -17);
            crest.lineTo(0, -10);
            crest.lineTo(3, -17);
            crest.lineTo(7, -9);
            g.fill(crest);
        }
        g.setStroke(new BasicStroke(1f));
    }
    // --8<-- [end:segment]

    /** The diving sub, nozzle up; {@code doubled} shows two nozzles while the double shot lasts. */
    void sub(Graphics2D g, boolean doubled) {
        Color hull = new Color(0xFF, 0xC8, 0x2E);
        if (dark) {
            g.setPaint(new RadialGradientPaint(0f, -6f, 30f, new float[]{0f, 1f},
                    new Color[]{new Color(255, 240, 180, 80), new Color(255, 240, 180, 0)}));
            g.fill(new Ellipse2D.Double(-30, -36, 60, 60));
        }
        g.setColor(new Color(0x8A, 0x9B, 0xA8));
        if (doubled) {
            g.fill(new RoundRectangle2D.Double(-8, -21, 5, 12, 3, 3));
            g.fill(new RoundRectangle2D.Double(3, -21, 5, 12, 3, 3));
        } else {
            g.fill(new RoundRectangle2D.Double(-3, -22, 6, 12, 3, 3));
        }
        g.setPaint(new GradientPaint(0f, -10f, hull.brighter(), 0f, 12f, new Color(0xD8, 0x8A, 0x10)));
        g.fill(new Ellipse2D.Double(-17, -10, 34, 22));
        g.setColor(new Color(0x2E, 0x3A, 0x48));
        g.fill(new Ellipse2D.Double(-8, -7, 16, 13));
        g.setPaint(new GradientPaint(-6f, -6f, new Color(0xB8, 0xF4, 0xFF), 6f, 6f, new Color(0x2C, 0x8C, 0xC8)));
        g.fill(new Ellipse2D.Double(-6, -5, 12, 9));
        g.setColor(new Color(255, 255, 255, 200));
        g.fill(new Ellipse2D.Double(-4, -4, 4, 3));
        g.setColor(new Color(0x5C, 0x6A, 0x78));
        g.fill(new RoundRectangle2D.Double(-22, -1, 7, 9, 3, 3));
        g.fill(new RoundRectangle2D.Double(15, -1, 7, 9, 3, 3));
    }

    /** The crab; {@code step} 0 or 1 moves its legs. */
    void crab(Graphics2D g, int step) {
        Color shell = new Color(0xE2, 0x3A, 0x3A);
        glow(g, 0, 0, 24, shell, 70);
        g.setColor(shell.darker());
        g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        double lift = step == 0 ? 0 : 2.5;
        for (int e = -1; e <= 1; e += 2) {
            for (int l = 0; l < 3; l++) {
                double up = (l % 2 == 0) == (e > 0) ? lift : -lift;
                g.draw(new QuadCurve2D.Double(e * 9, 2 + l * 3, e * 17, -2 + l * 4 - up, e * 20, 8 + l * 3 - up));
            }
            g.draw(new Line2D.Double(e * 8, -4, e * 16, -12));
            g.setColor(shell);
            g.fill(new Ellipse2D.Double(e * 18 - 6, -19, 12, 10));
            g.setColor(shell.darker());
            g.draw(new Line2D.Double(e * 18, -14, e * 18 + e * 4, -18 + (step == 0 ? 0 : 2)));
        }
        g.setPaint(new RadialGradientPaint(-3f, -4f, 16f, new float[]{0f, 1f},
                new Color[]{new Color(0xFF, 0x7A, 0x62), shell.darker()}));
        g.fill(new Ellipse2D.Double(-13, -8, 26, 17));
        for (int e = -1; e <= 1; e += 2) {
            g.setColor(Color.WHITE);
            g.fill(new Ellipse2D.Double(e * 5 - 3, -14, 6, 6));
            g.setColor(Color.BLACK);
            g.fill(new Ellipse2D.Double(e * 5 - 1.4, -12.5, 3, 3));
        }
        g.setStroke(new BasicStroke(1f));
    }

    /** The jellyfish; {@code pulse} 0 or 1 opens and closes its bell, {@code hurt} after the first hit. */
    void jelly(Graphics2D g, int pulse, boolean hurt) {
        Color bell = hurt ? new Color(0xFF, 0x9C, 0x6C) : new Color(0xF4, 0x8F, 0xD8);
        glow(g, 0, 0, 30, bell, 120);
        g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(new Color(bell.getRed(), bell.getGreen(), bell.getBlue(), 200));
        double sway = pulse == 0 ? 5 : -5;
        for (int i = -2; i <= 2; i++) {
            Path2D p = new Path2D.Double();
            p.moveTo(i * 4, 2);
            p.curveTo(i * 4 + sway, 10, i * 4 - sway, 18, i * 4 + 1, 26);
            g.draw(p);
        }
        double w = pulse == 0 ? 26 : 22;
        g.setPaint(new GradientPaint(0f, -14f, new Color(0xFF, 0xD6, 0xF2, 235), 0f, 4f,
                new Color(bell.getRed(), bell.getGreen() - 40, bell.getBlue() - 30, 220)));
        g.fill(new Arc2D.Double(-w / 2, -14, w, 30, 0, 180, Arc2D.CHORD));
        g.setColor(new Color(255, 255, 255, 170));
        g.fill(new Ellipse2D.Double(-7, -10, 5, 4));
        g.setStroke(new BasicStroke(1f));
    }

    /** The ray, gliding {@code dir} (+1 right); {@code beat} 0 or 1 moves its wings. */
    void ray(Graphics2D g, int dir, int beat) {
        Color back = new Color(0x4C, 0x5E, 0xB8);
        double span = beat == 0 ? 20 : 16;
        Path2D p = new Path2D.Double();
        p.moveTo(dir * 16, 0);
        p.curveTo(dir * 6, -6, -dir * 2, -span + 2, -dir * 10, -span);
        p.curveTo(-dir * 8, -8, -dir * 12, 0, -dir * 12, 0);
        p.curveTo(-dir * 12, 0, -dir * 8, 8, -dir * 10, span);
        p.curveTo(-dir * 2, span - 2, dir * 6, 6, dir * 16, 0);
        p.closePath();
        glow(g, 0, 0, 34, new Color(0x8C, 0xA0, 0xFF), 90);
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(back.darker());
        g.draw(new QuadCurve2D.Double(-dir * 12, 0, -dir * 24, -3, -dir * 34, 4));
        g.setPaint(new GradientPaint(0f, -20f, back.brighter(), 0f, 20f, back.darker()));
        g.fill(p);
        g.setColor(new Color(0xE8, 0xEC, 0xFF, 160));
        for (int k = 0; k < 4; k++) g.fill(new Ellipse2D.Double(-dir * (k * 3) - 1.5, -7 + k * 4.5, 3, 3));
        g.setColor(Color.WHITE);
        g.fill(new Ellipse2D.Double(dir * 9 - 2, -5, 4, 4));
        g.fill(new Ellipse2D.Double(dir * 9 - 2, 1, 4, 4));
        g.setStroke(new BasicStroke(1f));
    }

    /** The pearl clam: {@code open} shows the pearl. */
    void clam(Graphics2D g, boolean open) {
        Color shell = new Color(0xD9, 0xC8, 0xF0);
        glow(g, 0, 2, 22, new Color(0xFF, 0xF6, 0xD8), 120);
        g.setPaint(new GradientPaint(0f, 0f, shell.brighter(), 0f, 10f, shell.darker()));
        g.fill(new Arc2D.Double(-12, -6, 24, 18, 180, 180, Arc2D.CHORD));
        if (open) {
            g.setPaint(new RadialGradientPaint(-1.5f, -1.5f, 6f, new float[]{0f, 1f},
                    new Color[]{Color.WHITE, new Color(0xE8, 0xE0, 0xF4)}));
            g.fill(new Ellipse2D.Double(-4.5, -4, 9, 9));
        }
        g.setPaint(new GradientPaint(0f, -12f, shell.brighter(), 0f, 2f, shell));
        double lid = open ? -10 : -4;
        g.fill(new Arc2D.Double(-12, lid - 6, 24, 14, 0, 180, Arc2D.CHORD));
        g.setColor(new Color(0x8A, 0x7A, 0xA8));
        g.setStroke(new BasicStroke(1f));
        for (int i = -2; i <= 2; i++) g.draw(new Line2D.Double(i * 3.5, 3, i * 4.5, 10));
    }
}
