package menu.screens;

import static org.junit.jupiter.api.Assertions.assertFalse;

import game.GameMode;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import javax.swing.Timer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

// 게임 루프 스레드는 시작하지 않고(windowOpened 호출 안 함), 화면 구성과 렌더 틱만 검증한다
class GameScreenTest {
    private GameScreen screen;

    @BeforeEach
    void setUp() {
        screen = new GameScreen(GameMode.NORMAL);
    }

    @AfterEach
    void tearDown() throws Exception {
        Field timerField = GameScreen.class.getDeclaredField("renderTimer");
        timerField.setAccessible(true);
        ((Timer) timerField.get(screen)).stop();
        screen.dispose();
    }

    @Test
    void renderTickUpdatesSnapshotWithoutFinishingNewGame() throws Exception {
        Method onTick = GameScreen.class.getDeclaredMethod("onTick");
        onTick.setAccessible(true);
        onTick.invoke(screen);
        onTick.invoke(screen);

        assertFalse(screen.finishBattleIfEnded());
    }

    @Test
    void roundResultIsIgnoredInSinglePlayer() {
        screen.showRoundResult();

        assertFalse(screen.finishBattleIfEnded());
    }
}
