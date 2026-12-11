package eu.amadeos.games.reef.repository;

import eu.amadeos.gameengine.swing.RenderMode;
import eu.amadeos.games.reef.domain.Difficulty;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.awt.event.KeyEvent;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReefSettingsTest {
    @TempDir
    Path dir;

    @Test
    void defaultsAndChangesAreKept() throws Exception {
        ReefSettings settings = new ReefSettings(dir.resolve("reef.properties"));
        assertEquals(RenderMode.DIRECT, settings.renderMode());
        assertTrue(settings.sound());
        assertEquals(Difficulty.NORMAL, settings.difficulty());
        settings.setRenderMode(RenderMode.PIXEL);
        settings.setSound(false);
        settings.setDifficulty(Difficulty.HARD);
        ReefSettings again = new ReefSettings(dir.resolve("reef.properties"));
        assertEquals(RenderMode.PIXEL, again.renderMode());
        assertFalse(again.sound());
        assertEquals(Difficulty.HARD, again.difficulty());
        Files.writeString(dir.resolve("reef.properties"), "keys.left=J NUMPAD4\n", StandardOpenOption.APPEND);
        assertArrayEquals(new int[]{KeyEvent.VK_J, KeyEvent.VK_NUMPAD4}, again.keys("left", KeyEvent.VK_LEFT));
        assertArrayEquals(new int[]{KeyEvent.VK_RIGHT}, again.keys("right", KeyEvent.VK_RIGHT));
    }

    @Test
    void anUnknownDifficultyIsNormal() throws Exception {
        Files.writeString(dir.resolve("reef.properties"), "difficulty=insane\n");
        assertEquals(Difficulty.NORMAL, new ReefSettings(dir.resolve("reef.properties")).difficulty());
    }
}
