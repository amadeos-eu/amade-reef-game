package eu.amadeos.games.reef.ui.game;

import eu.amadeos.commons.i18n.Messages;
import eu.amadeos.gameengine.sprite.Sprite;
import eu.amadeos.games.reef.domain.Field;
import eu.amadeos.games.reef.domain.Game;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Rectangle2D;
import java.util.HashMap;
import java.util.Map;

/**
 * The overlay: score, best score and wave in the band at the top, the subs left beside the score, the
 * points of what was shot, and the texts of the title, pause and end screens. The canvas draws it after
 * the world, at the full size of the screen, so the letters are sharp in every render mode.
 */
final class Hud {
    static final Color CHALK = Color.WHITE;
    static final Color GOLD = new Color(0xFF, 0xD0, 0x60);
    static final Color FOAM = new Color(0xC8, 0xF4, 0xFF);
    static final Color VEIL = new Color(0, 10, 20, 150);

    private final Messages msg;
    private final Sprite sub;
    private final Font score = new Font(Font.SANS_SERIF, Font.BOLD, 15);
    private final Font small = new Font(Font.SANS_SERIF, Font.PLAIN, 11);
    private final Font points = new Font(Font.SANS_SERIF, Font.BOLD, 10);
    private final Map<Integer, Font> fonts = new HashMap<>();
    private final Rectangle2D.Double veil = new Rectangle2D.Double(0, Field.TOP, Field.WIDTH, Field.HEIGHT - Field.TOP);

    Hud(Messages msg, Sprite sub) {
        this.msg = msg;
        this.sub = sub;
    }

    // --8<-- [start:hud]
    /** The score at the left with a small sub for each one waiting, the best in the middle, the wave at the right. */
    void status(Graphics2D g, Game game, Effects effects, long best) {
        g.setColor(CHALK);
        g.setFont(score);
        g.drawString(msg.format("hud.score", game.score()), 8f, 19f);
        int scoreWidth = g.getFontMetrics().stringWidth(msg.format("hud.score", game.score()));
        int waiting = game.lives() - (game.sub() != null ? 1 : 0);
        for (int i = 0; i < waiting; i++) {
            double x = 8 + scoreWidth + 8 + i * 15;
            if (x > Field.WIDTH / 2 - 50) break;
            sub.draw(g, x, 5);
        }
        g.setFont(small);
        FontMetrics fm = g.getFontMetrics();
        g.setColor(new Color(255, 255, 255, 190));
        String bestText = msg.format("hud.best", Math.max(best, game.score()));
        g.drawString(bestText, (float) (Field.WIDTH * 0.62 - fm.stringWidth(bestText) / 2.0), 18f);
        String wave = msg.format("hud.wave", game.wave());
        g.drawString(wave, (float) (Field.WIDTH - 8 - fm.stringWidth(wave)), 18f);
        labels(g, effects);
    }
    // --8<-- [end:hud]

    private void labels(Graphics2D g, Effects effects) {
        g.setFont(points);
        g.setColor(GOLD);
        for (int i = 0; i < Effects.LABELS; i++) {
            double age = effects.time() - effects.labelTime[i];
            if (age < 0 || age > Effects.LABEL_SECONDS) continue;
            String text = Integer.toString(effects.labelPoints[i]);
            g.drawString(text, (float) (effects.labelX[i] - g.getFontMetrics().stringWidth(text) / 2.0),
                    (float) (effects.labelY[i] - 8 - age * 14));
        }
    }

    /** Darkens the water so text over it stays readable. */
    void veil(Graphics2D g) {
        Object smoothing = g.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        g.setColor(VEIL);
        g.fill(veil);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, smoothing);
    }

    /** A line of text centred horizontally, its baseline at {@code y}. */
    void text(Graphics2D g, String line, double y, int size, boolean bold, Color colour) {
        g.setFont(fonts.computeIfAbsent(2 * size + (bold ? 1 : 0),
                key -> new Font(Font.SANS_SERIF, bold ? Font.BOLD : Font.PLAIN, size)));
        g.setColor(colour);
        g.drawString(line, (float) (Field.WIDTH - g.getFontMetrics().stringWidth(line)) / 2, (float) y);
    }
}
