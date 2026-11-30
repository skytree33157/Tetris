package menu.screens;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;

import javax.swing.JPanel;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

// 스코어보드 필터 키: 좌우는 난이도, Tab은 모드를 바꾼다 (Enter/Esc는 메뉴 복귀로 이어져 제외)
class ScoreboardScreenTest {
    private ScoreboardScreen screen;

    @AfterEach
    void tearDown() {
        if (screen != null) {
            screen.dispose();
        }
    }

    @Test
    void filterKeysChangeCategoryWithoutLeavingScreen() {
        screen = new ScoreboardScreen();
        KeyListener listener = screen.getKeyListeners()[0];

        listener.keyPressed(keyEvent(KeyEvent.VK_RIGHT));
        listener.keyPressed(keyEvent(KeyEvent.VK_LEFT));
        listener.keyPressed(keyEvent(KeyEvent.VK_LEFT));
        listener.keyPressed(keyEvent(KeyEvent.VK_TAB));

        assertTrue(screen.isDisplayable());
    }

    private KeyEvent keyEvent(int keyCode) {
        return new KeyEvent(new JPanel(), KeyEvent.KEY_PRESSED, System.currentTimeMillis(),
                0, keyCode, KeyEvent.CHAR_UNDEFINED);
    }
}
