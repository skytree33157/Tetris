package menu.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;

import javax.swing.JPanel;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

// 시작 메뉴 키 입력: 위/아래 이동만 검사 (Enter는 화면 전환과 System.exit으로 이어져 제외)
class StartMenuScreenTest {
    private StartMenuScreen screen;

    @AfterEach
    void tearDown() {
        if (screen != null) {
            screen.dispose();
        }
    }

    @Test
    void arrowKeysMoveSelectionAndWrapAround() throws Exception {
        screen = new StartMenuScreen();
        KeyListener listener = screen.getKeyListeners()[0];
        int lastIndex = screen.getMenuItemCount() - 1;

        assertEquals(0, screen.getSelectedIndex());

        listener.keyPressed(keyEvent(KeyEvent.VK_DOWN));
        assertEquals(1, screen.getSelectedIndex());

        listener.keyPressed(keyEvent(KeyEvent.VK_UP));
        assertEquals(0, screen.getSelectedIndex());

        listener.keyPressed(keyEvent(KeyEvent.VK_UP));
        assertEquals(lastIndex, screen.getSelectedIndex());

        listener.keyPressed(keyEvent(KeyEvent.VK_DOWN));
        assertEquals(0, screen.getSelectedIndex());
    }

    @Test
    void otherKeysDoNotChangeSelection() {
        screen = new StartMenuScreen();
        KeyListener listener = screen.getKeyListeners()[0];
        listener.keyPressed(keyEvent(KeyEvent.VK_DOWN));

        listener.keyPressed(keyEvent(KeyEvent.VK_A));
        listener.keyReleased(keyEvent(KeyEvent.VK_UP));
        listener.keyTyped(keyEvent(KeyEvent.VK_UP));

        assertEquals(1, screen.getSelectedIndex());
    }

    private KeyEvent keyEvent(int keyCode) {
        return new KeyEvent(new JPanel(), KeyEvent.KEY_PRESSED, System.currentTimeMillis(),
                0, keyCode, KeyEvent.CHAR_UNDEFINED);
    }
}
