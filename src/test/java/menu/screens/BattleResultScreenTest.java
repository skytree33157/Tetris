package menu.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.JFrame;
import javax.swing.JPanel;

import org.junit.jupiter.api.Test;

import menu.BattleResult;

// 대전 결과 화면 버튼 이동: 대전 메뉴 ↔ 시작 메뉴, 양 끝에서 순환
class BattleResultScreenTest {
    @Test
    void selectionWrapsBetweenTwoButtons() {
        assertEquals(BattleResultScreen.START_MENU_INDEX,
                BattleResultScreen.next(BattleResultScreen.BATTLE_MENU_INDEX, 1));
        assertEquals(BattleResultScreen.BATTLE_MENU_INDEX,
                BattleResultScreen.next(BattleResultScreen.START_MENU_INDEX, 1));
        assertEquals(BattleResultScreen.START_MENU_INDEX,
                BattleResultScreen.next(BattleResultScreen.BATTLE_MENU_INDEX, -1));
    }

    @Test
    void localEnterOnDefaultOpensBattleMenu() {
        List<JFrame> opened = new ArrayList<>();
        BattleResultScreen screen = localScreen(opened);
        try {
            press(screen, KeyEvent.VK_ENTER);
            assertEquals(1, opened.size());
            assertInstanceOf(BattleMenuScreen.class, opened.get(0));
            assertFalse(screen.isDisplayable());
        } finally {
            disposeAll(screen, opened);
        }
    }

    @Test
    void localRightThenEnterOpensStartMenu() {
        List<JFrame> opened = new ArrayList<>();
        BattleResultScreen screen = localScreen(opened);
        try {
            press(screen, KeyEvent.VK_RIGHT);
            press(screen, KeyEvent.VK_ENTER);
            assertInstanceOf(StartMenuScreen.class, opened.get(0));
        } finally {
            disposeAll(screen, opened);
        }
    }

    @Test
    void localEscapeOpensBattleMenu() {
        List<JFrame> opened = new ArrayList<>();
        BattleResultScreen screen = localScreen(opened);
        try {
            press(screen, KeyEvent.VK_ESCAPE);
            assertInstanceOf(BattleMenuScreen.class, opened.get(0));
        } finally {
            disposeAll(screen, opened);
        }
    }

    @Test
    void p2pLobbyButtonRunsLobbyCallbackWithoutOpeningFrame() {
        List<JFrame> opened = new ArrayList<>();
        AtomicInteger lobby = new AtomicInteger();
        AtomicInteger leave = new AtomicInteger();
        BattleResultScreen screen = p2pScreen(opened, lobby, leave);
        try {
            press(screen, KeyEvent.VK_ENTER);
            assertEquals(1, lobby.get());
            assertEquals(0, leave.get());
            assertTrue(opened.isEmpty());
        } finally {
            disposeAll(screen, opened);
        }
    }

    @Test
    void p2pBattleMenuButtonLeavesSessionThenOpensBattleMenu() {
        List<JFrame> opened = new ArrayList<>();
        AtomicInteger lobby = new AtomicInteger();
        AtomicInteger leave = new AtomicInteger();
        BattleResultScreen screen = p2pScreen(opened, lobby, leave);
        try {
            press(screen, KeyEvent.VK_RIGHT);
            press(screen, KeyEvent.VK_ENTER);
            assertEquals(0, lobby.get());
            assertEquals(1, leave.get());
            assertInstanceOf(BattleMenuScreen.class, opened.get(0));
        } finally {
            disposeAll(screen, opened);
        }
    }

    @Test
    void p2pEscapeReturnsToLobbyWithoutLeaving() {
        List<JFrame> opened = new ArrayList<>();
        AtomicInteger lobby = new AtomicInteger();
        AtomicInteger leave = new AtomicInteger();
        BattleResultScreen screen = p2pScreen(opened, lobby, leave);
        try {
            press(screen, KeyEvent.VK_ESCAPE);
            assertEquals(1, lobby.get());
            assertEquals(0, leave.get());
            assertTrue(opened.isEmpty());
        } finally {
            disposeAll(screen, opened);
        }
    }

    private static BattleResultScreen localScreen(List<JFrame> opened) {
        return new BattleResultScreen(sampleResult(), null, null, opened::add);
    }

    private static BattleResultScreen p2pScreen(List<JFrame> opened, AtomicInteger lobby,
            AtomicInteger leave) {
        return new BattleResultScreen(sampleResult(), lobby::incrementAndGet, leave::incrementAndGet,
                opened::add);
    }

    private static BattleResult sampleResult() {
        BattleResult.Side one = new BattleResult.Side("1P", 100, 1, 2, true, new int[0][0]);
        BattleResult.Side two = new BattleResult.Side("2P", 50, 1, 1, false, new int[0][0]);
        return new BattleResult(one, two, BattleResult.Outcome.RIGHT_WINS, false, "테스트", 1000L);
    }

    private static void press(BattleResultScreen screen, int keyCode) {
        screen.getKeyListeners()[0].keyPressed(
                new KeyEvent(new JPanel(), KeyEvent.KEY_PRESSED, 0, 0, keyCode, KeyEvent.CHAR_UNDEFINED));
    }

    private static void disposeAll(JFrame screen, List<JFrame> opened) {
        screen.dispose();
        opened.forEach(JFrame::dispose);
    }
}
