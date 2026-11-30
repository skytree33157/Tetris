package menu.screens;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;

import javax.swing.JPanel;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

// 방 만들기 화면: 게임 방식 좌우 이동만 검사 (Enter/Esc는 소켓 열기·화면 전환으로 이어져 제외)
class P2PHostScreenTest {
    private P2PHostScreen screen;

    @AfterEach
    void tearDown() {
        if (screen != null) {
            screen.dispose();
        }
    }

    @Test
    void modeKeysCycleWithoutOpeningRoom() {
        screen = new P2PHostScreen();
        KeyListener listener = screen.getKeyListeners()[0];

        listener.keyPressed(keyEvent(KeyEvent.VK_RIGHT));
        listener.keyPressed(keyEvent(KeyEvent.VK_RIGHT));
        listener.keyPressed(keyEvent(KeyEvent.VK_LEFT));

        assertTrue(screen.isDisplayable());
    }

    private KeyEvent keyEvent(int keyCode) {
        return new KeyEvent(new JPanel(), KeyEvent.KEY_PRESSED, System.currentTimeMillis(),
                0, keyCode, KeyEvent.CHAR_UNDEFINED);
    }
}
