package menu.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.event.KeyEvent;
import java.awt.event.WindowEvent;
import java.awt.event.WindowListener;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JFrame;
import javax.swing.JPanel;

import org.junit.jupiter.api.Test;

// 대전 메뉴 이동: 로컬 대전 / 방 만들기 / 참여하기 / 뒤로 모두 선택할 수 있다
class BattleMenuScreenTest {
    @Test
    void everyItemIsEnabled() {
        assertTrue(BattleMenuScreen.isEnabledItem(BattleMenuScreen.LOCAL_INDEX));
        assertTrue(BattleMenuScreen.isEnabledItem(BattleMenuScreen.HOST_INDEX));
        assertTrue(BattleMenuScreen.isEnabledItem(BattleMenuScreen.JOIN_INDEX));
        assertTrue(BattleMenuScreen.isEnabledItem(BattleMenuScreen.BACK_INDEX));
    }

    @Test
    void navigationStartsAtLocalBattleAndWraps() {
        assertEquals(BattleMenuScreen.LOCAL_INDEX, BattleMenuScreen.nextEnabled(-1, 1));
        assertEquals(BattleMenuScreen.BACK_INDEX, BattleMenuScreen.nextEnabled(BattleMenuScreen.LOCAL_INDEX, -1));
        assertEquals(BattleMenuScreen.LOCAL_INDEX, BattleMenuScreen.nextEnabled(BattleMenuScreen.BACK_INDEX, 1));
        assertEquals(BattleMenuScreen.HOST_INDEX, BattleMenuScreen.nextEnabled(BattleMenuScreen.LOCAL_INDEX, 1));
    }

    @Test
    void enterOnLocalBattleOpensLocalSetup() {
        List<JFrame> opened = new ArrayList<>();
        BattleMenuScreen screen = new BattleMenuScreen(opened::add);
        try {
            press(screen, KeyEvent.VK_ENTER);
            assertInstanceOf(LocalBattleSetupScreen.class, opened.get(0));
            assertFalse(screen.isDisplayable());
        } finally {
            disposeAll(screen, opened);
        }
    }

    @Test
    void upFromFirstItemWrapsToBackAndEnterReturnsToStart() {
        List<JFrame> opened = new ArrayList<>();
        BattleMenuScreen screen = new BattleMenuScreen(opened::add);
        try {
            press(screen, KeyEvent.VK_UP);
            press(screen, KeyEvent.VK_ENTER);
            assertInstanceOf(StartMenuScreen.class, opened.get(0));
        } finally {
            disposeAll(screen, opened);
        }
    }

    @Test
    void escapeReturnsToStartMenu() {
        List<JFrame> opened = new ArrayList<>();
        BattleMenuScreen screen = new BattleMenuScreen(opened::add);
        try {
            press(screen, KeyEvent.VK_ESCAPE);
            assertInstanceOf(StartMenuScreen.class, opened.get(0));
        } finally {
            disposeAll(screen, opened);
        }
    }

    @Test
    void closingWindowReturnsToStartMenu() {
        List<JFrame> opened = new ArrayList<>();
        BattleMenuScreen screen = new BattleMenuScreen(opened::add);
        try {
            WindowEvent closing = new WindowEvent(screen, WindowEvent.WINDOW_CLOSING);
            for (WindowListener listener : screen.getWindowListeners()) {
                listener.windowClosing(closing);
            }
            assertInstanceOf(StartMenuScreen.class, opened.get(0));
        } finally {
            disposeAll(screen, opened);
        }
    }

    private static void press(BattleMenuScreen screen, int keyCode) {
        screen.getKeyListeners()[0].keyPressed(
                new KeyEvent(new JPanel(), KeyEvent.KEY_PRESSED, 0, 0, keyCode, KeyEvent.CHAR_UNDEFINED));
    }

    private static void disposeAll(JFrame screen, List<JFrame> opened) {
        screen.dispose();
        opened.forEach(JFrame::dispose);
    }
}
