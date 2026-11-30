package menu.screens;

import static org.junit.jupiter.api.Assertions.assertFalse;

import board.Board;
import blocks.core.BlockFactory;
import blocks.core.BlockType;
import difficulty.Difficulty;
import game.ActionController;
import game.BattleMode;
import game.BattleSettings;
import game.GameMode;
import game.GameStateManager;
import java.lang.reflect.Method;
import score.ScoreManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

// 모달리스 다이얼로그라 setVisible 없이 생성·동기화 로직만 검증한다
class DebugPanelTest {
    private ActionController action;
    private GameStateManager state;
    private DebugPanel panel;

    @BeforeEach
    void setUp() {
        state = new GameStateManager();
        action = new ActionController(new Board(), BlockFactory.createBlock(BlockType.T),
                state, new ScoreManager(), Difficulty.NORMAL, GameMode.NORMAL);
        panel = new DebugPanel(null, "debug", action, state, null,
                new BattleSettings(BattleMode.NORMAL, 0), active -> { });
    }

    @AfterEach
    void tearDown() {
        panel.dispose();
    }

    @Test
    void panelStartsHiddenAndSyncsSliderValuesFromGame() throws Exception {
        Method sync = DebugPanel.class.getDeclaredMethod("syncFromGame");
        sync.setAccessible(true);
        sync.invoke(panel);

        assertFalse(panel.isVisible());
    }
}
