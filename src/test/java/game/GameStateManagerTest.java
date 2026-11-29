package game;

import difficulty.Difficulty;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GameStateManagerTest {

    private GameStateManager manager;

    @BeforeEach
    void setUp() {
        manager = new GameStateManager();
    }

    @Test // 초기 상태 테스트
          // (초기값 : dropSpeed=1000, countBlock=0, countClearLine=0, totalLinesCleared=0, currentLevel=1, gameOver=false)
    void startsWithDefaultState() {
        assertAll(
                () -> assertEquals(1000, manager.getDropSpeed()),
                () -> assertEquals(0, manager.getCountBlock()),
                () -> assertEquals(0, manager.getCountClearLine()),
                () -> assertEquals(0, manager.getTotalLinesCleared()),
                () -> assertEquals(1, manager.getCurrentLevel()),
                () -> assertFalse(manager.isGameOver())
        );
    }

    @Test // 블록 25개 고정 시 레벨업, 24개까지는 유지
    void levelsUpAfterTwentyFiveBlocks() {
        for (int i = 0; i < 24; i++) {
            manager.updateLevelUp(0);
        }
        assertEquals(1, manager.getCurrentLevel());

        manager.updateLevelUp(0);

        assertEquals(2, manager.getCurrentLevel());
        assertEquals(800, manager.getDropSpeed());
        assertEquals(0, manager.getCountBlock());
    }

    @Test // 8줄 삭제 시 레벨업, 블록·줄 진행도 모두 초기화
    void levelsUpAfterEightLinesAndResetsBothCounters() {
        manager.updateLevelUp(0);
        manager.updateLevelUp(7);
        assertEquals(1, manager.getCurrentLevel());

        manager.updateLevelUp(1);

        assertEquals(2, manager.getCurrentLevel());
        assertEquals(0, manager.getCountClearLine());
        assertEquals(0, manager.getCountBlock());
        assertEquals(8, manager.getTotalLinesCleared());
    }

    @Test // HUD가 사용하는 레벨업 기준값
    void levelSettingsExposeThresholds() {
        int[] lv = manager.getLevelSettings();
        assertEquals(25, lv[2]);
        assertEquals(8, lv[3]);
        assertEquals(1000, lv[4]);
    }

    @Test // 난이도별 속도표: 레벨 1은 1초, 이후 NORMAL 20%·EASY 16%·HARD 24%씩 감소
    void dropSpeedTableDependsOnDifficulty() {
        int[] normal = {1000, 800, 640, 512, 410, 328, 262, 210, 168, 134};
        int[] easy = {1000, 840, 706, 593, 498, 418, 351, 295, 248, 208};
        int[] hard = {1000, 760, 578, 439, 334, 254, 193, 146, 111, 100};
        for (int level = 1; level <= 10; level++) {
            assertEquals(normal[level - 1], GameStateManager.dropSpeedFor(level, Difficulty.NORMAL));
            assertEquals(easy[level - 1], GameStateManager.dropSpeedFor(level, Difficulty.EASY));
            assertEquals(hard[level - 1], GameStateManager.dropSpeedFor(level, Difficulty.HARD));
        }
    }

    @Test // 같은 진행이면 난이도가 높을수록 빠르다
    void harderDifficultyIsFasterAtSameLevel() {
        int[] speeds = new int[3];
        Difficulty[] difficulties = {Difficulty.EASY, Difficulty.NORMAL, Difficulty.HARD};
        for (int i = 0; i < 3; i++) {
            GameStateManager state = new GameStateManager();
            state.setDifficulty(difficulties[i]);
            state.updateLevelUp(8);
            state.updateLevelUp(8);
            assertEquals(3, state.getCurrentLevel());
            speeds[i] = state.getDropSpeed();
        }
        assertTrue(speeds[0] > speeds[1] && speeds[1] > speeds[2]);
    }

    @Test // Slow: 한 단계 느려졌다가 10블록 뒤 복구, 레벨은 유지
    void slowItemLowersSpeedForTenBlocks() {
        manager.updateLevelUp(8);
        manager.updateLevelUp(8);
        assertEquals(640, manager.getDropSpeed());

        manager.applySlowItem(1);
        assertEquals(800, manager.getDropSpeed());
        assertEquals(3, manager.getCurrentLevel());

        for (int i = 0; i < 9; i++) {
            manager.updateLevelUp(0);
        }
        assertEquals(800, manager.getDropSpeed());

        manager.updateLevelUp(0);
        assertEquals(640, manager.getDropSpeed());
    }

    @Test // Slow는 초기 속도보다 느려지지 않는다
    void slowItemNeverGoesBelowInitialSpeed() {
        manager.applySlowItem(1);
        assertEquals(1000, manager.getDropSpeed());

        manager.updateLevelUp(8);
        manager.applySlowItem(1);
        manager.applySlowItem(3);
        assertEquals(1000, manager.getDropSpeed());
    }

    @Test // 최대 레벨과 최소 드롭 속도
    void levelAndDropSpeedAreCapped() {
        manager.setDifficulty(Difficulty.HARD);
        for (int i = 0; i < 1000; i++) {
            manager.updateLevelUp(8);
        }

        assertEquals(10, manager.getCurrentLevel());
        assertEquals(100, manager.getDropSpeed());
    }

    @Test // 게임 오버 설정 테스트
    void canSetGameOver() {
        manager.setGameOver(true);

        assertTrue(manager.isGameOver());
    }

    @Test // 디버그 레벨 설정은 범위를 벗어나면 클램프된다
    void debugLevelIsClamped() {
        manager.setDebugLevel(99);
        assertEquals(GameStateManager.MAX_LEVEL, manager.getCurrentLevel());

        manager.setDebugLevel(0);
        assertEquals(1, manager.getCurrentLevel());
    }

    @Test // 디버그 드롭 속도는 허용 범위로 클램프된다
    void debugDropSpeedIsClamped() {
        manager.setDebugDropSpeed(1);
        assertEquals(GameStateManager.DEBUG_MIN_DROP_SPEED, manager.getDropSpeed());

        manager.setDebugDropSpeed(100000);
        assertEquals(GameStateManager.DEBUG_MAX_DROP_SPEED, manager.getDropSpeed());
    }
}