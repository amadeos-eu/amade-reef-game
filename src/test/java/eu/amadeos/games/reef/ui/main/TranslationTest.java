package eu.amadeos.games.reef.ui.main;

import eu.amadeos.commons.i18n.Language;
import eu.amadeos.commons.i18n.Messages;
import eu.amadeos.commons.i18n.Mnemonics;
import eu.amadeos.commons.i18n.TranslationCheck;
import eu.amadeos.gameengine.swing.GameTexts;
import eu.amadeos.games.reef.bootstrap.ReefModule;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TranslationTest {
    @Test
    void everyLanguageHasEveryText() {
        assertEquals(Map.of(), TranslationCheck.problems(ReefModule.class, ReefModule.MESSAGES));
    }

    @Test
    void textsAreFormattedInTheLanguage() {
        Messages german = Messages.load(ReefModule.class, ReefModule.MESSAGES, Locale.GERMANY);
        assertEquals("12.340 Punkte, Welle 4.", german.format("scores.reached", 12340, 4));
        assertEquals("12.340", german.format("hud.score", 12340));
    }

    /** The Game menu mixes the engine's entries with the game's own; no two may share a letter. */
    @Test
    void mnemonicsAreUniqueInTheGameMenu() {
        Map<String, String> clashes = new HashMap<>();
        for (Language language : Language.values()) {
            Messages engine = GameTexts.load(language.locale());
            Messages game = Messages.load(ReefModule.class, ReefModule.MESSAGES, language.locale());
            List<String> texts = List.of(engine.get("menu.game.new"), game.get("menu.game.pause"),
                    game.get("menu.game.sound"), game.get("menu.game.difficulty"), engine.get("menu.game.graphics"), engine.get("menu.game.frame-times"),
                    engine.get("menu.game.full-screen"), engine.get("menu.game.scores"), engine.get("menu.game.exit"));
            Map<Character, String> seen = new HashMap<>();
            for (String text : texts) {
                Mnemonics.Text t = Mnemonics.parse(text);
                if (t.index() < 0) {
                    clashes.put(language.code() + " " + text, "no mnemonic");
                    continue;
                }
                String other = seen.put(Character.toLowerCase(t.text().charAt(t.index())), text);
                if (other != null) clashes.put(language.code() + " " + text, other);
            }
        }
        assertEquals(Map.of(), clashes);
    }

    @Test
    void theDifficultiesHaveDifferentMnemonics() {
        for (Language language : Language.values()) {
            Messages game = Messages.load(ReefModule.class, ReefModule.MESSAGES, language.locale());
            java.util.Set<Character> seen = new java.util.HashSet<>();
            for (String id : List.of("easy", "normal", "hard")) {
                Mnemonics.Text t = Mnemonics.parse(game.get("difficulty." + id));
                assertEquals(true, t.index() >= 0 && seen.add(Character.toLowerCase(t.text().charAt(t.index()))),
                        language.code() + " " + id);
            }
        }
    }
}
