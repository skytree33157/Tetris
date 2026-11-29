package menu.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import blocks.style.ColorMode;
import difficulty.Difficulty;
import java.awt.Frame;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.swing.JPanel;
import menu.settings.AppSettings;
import menu.settings.KeyAction;
import menu.settings.ScreenSize;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SettingsScreenTest {
    private static final int DOWN_TO_COLOR_MODE = 1;
    private static final int DOWN_TO_KEY_CONFIG = 6;

    private SettingsScreen screen;
    private KeyListener keys;

    @BeforeEach
    void setUp() {
        AppSettings.getInstance().resetToDefaults();
        screen = new SettingsScreen(new Frame(), () -> { }, () -> { });
        keys = screen.getKeyListeners()[0];
    }

    @AfterEach
    void tearDown() {
        screen.dispose();
        AppSettings.getInstance().resetToDefaults();
    }

    @Test
    void rightAndLeftOnScreenSizeRowCycleAndWrap() {
        ScreenSize initial = AppSettings.getInstance().getScreenSize();
        press(KeyEvent.VK_RIGHT);
        assertEquals(ScreenSize.values()[(initial.ordinal() + 1) % ScreenSize.values().length],
                AppSettings.getInstance().getScreenSize());

        press(KeyEvent.VK_LEFT);
        assertEquals(initial, AppSettings.getInstance().getScreenSize());

        press(KeyEvent.VK_LEFT);
        assertEquals(ScreenSize.values()[(initial.ordinal() - 1 + ScreenSize.values().length)
                % ScreenSize.values().length], AppSettings.getInstance().getScreenSize());
    }

    @Test
    void downMovesSelectionToColorModeRow() {
        ColorMode initial = AppSettings.getInstance().getColorMode();
        for (int i = 0; i < DOWN_TO_COLOR_MODE; i++) {
            press(KeyEvent.VK_DOWN);
        }
        press(KeyEvent.VK_RIGHT);
        assertEquals(ColorMode.values()[(initial.ordinal() + 1) % ColorMode.values().length],
                AppSettings.getInstance().getColorMode());
    }

    @Test
    void upFromFirstRowWrapsToLastRowWithoutChangingValues() {
        ScreenSize initial = AppSettings.getInstance().getScreenSize();
        press(KeyEvent.VK_UP);
        press(KeyEvent.VK_RIGHT);
        assertEquals(initial, AppSettings.getInstance().getScreenSize());
    }

    @Test
    void escapeDuringRebindCancelsWithoutChangingKeys() {
        int original = AppSettings.getInstance().getKey(KeyAction.MOVE_LEFT);
        startRebind();
        press(KeyEvent.VK_A);
        press(KeyEvent.VK_ESCAPE);
        assertEquals(original, AppSettings.getInstance().getKey(KeyAction.MOVE_LEFT));
    }

    @Test
    void completingAllRebindStepsStoresEveryNewKey() {
        startRebind();
        int[] newKeys = {KeyEvent.VK_A, KeyEvent.VK_B, KeyEvent.VK_C,
                KeyEvent.VK_D, KeyEvent.VK_E, KeyEvent.VK_F};
        for (int key : newKeys) {
            press(key);
        }
        KeyAction[] actions = KeyAction.values();
        for (int i = 0; i < actions.length; i++) {
            assertEquals(newKeys[i], AppSettings.getInstance().getKey(actions[i]));
        }
    }

    @Test
    void pressingPDuringRebindIsRejectedAndKeepsStep() {
        int original = AppSettings.getInstance().getKey(KeyAction.MOVE_LEFT);
        startRebind();
        press(KeyEvent.VK_P);
        press(KeyEvent.VK_ESCAPE);
        assertEquals(original, AppSettings.getInstance().getKey(KeyAction.MOVE_LEFT));
    }

    @Test
    void escapeOutsideRebindRunsCloseCallback() {
        AtomicBoolean closed = new AtomicBoolean(false);
        screen.dispose();
        screen = new SettingsScreen(new Frame(), () -> closed.set(true), () -> { });
        keys = screen.getKeyListeners()[0];
        press(KeyEvent.VK_ESCAPE);
        assertTrue(closed.get());
    }

    private void startRebind() {
        for (int i = 0; i < DOWN_TO_KEY_CONFIG; i++) {
            press(KeyEvent.VK_DOWN);
        }
        press(KeyEvent.VK_ENTER);
    }

    private void press(int keyCode) {
        keys.keyPressed(new KeyEvent(new JPanel(), KeyEvent.KEY_PRESSED,
                System.currentTimeMillis(), 0, keyCode, KeyEvent.CHAR_UNDEFINED));
    }

    @Test
    void difficultySelectionCyclesForwardAndBackwardAndWraps() {
        assertEquals(Difficulty.NORMAL, SettingsScreen.cycleDifficulty(Difficulty.EASY, 1));
        assertEquals(Difficulty.HARD, SettingsScreen.cycleDifficulty(Difficulty.NORMAL, 1));
        assertEquals(Difficulty.EASY, SettingsScreen.cycleDifficulty(Difficulty.HARD, 1));
        assertEquals(Difficulty.HARD, SettingsScreen.cycleDifficulty(Difficulty.EASY, -1));
        assertEquals(Difficulty.EASY, SettingsScreen.cycleDifficulty(Difficulty.NORMAL, -1));
        assertEquals(Difficulty.NORMAL, SettingsScreen.cycleDifficulty(Difficulty.HARD, -1));
    }
}
