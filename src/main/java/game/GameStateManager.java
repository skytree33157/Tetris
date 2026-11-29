package game;

import difficulty.Difficulty;

// 게임 상태(게임오버, 하강속도(레벨업)) 관리 클래스

public class GameStateManager {
    private int countBlock = 0;
    private int countClearLine = 0;
    private volatile int totalLinesCleared = 0; //레베업으로 리셋되지 않는 누적 줄 수 (HUD 표시)
    private volatile int currentLevel = 1;
    private volatile int slowLevels = 0; // Slow 효과로 낮춘 속도 단계 수
    private int slowBlocksLeft = 0; // Slow 효과가 남은 블록 수
    private volatile int debugDropSpeed = 0; // 디버그 모드로 직접 지정한 하강 간격(ms), 0이면 미사용
    private volatile boolean gameOver = false; // 게임 오버인지 아닌지 확인
    private volatile Difficulty difficulty = Difficulty.NORMAL; // 게임 난이도

    private static final int INITIAL_DROP_SPEED = 1000; // 시작 속도: 1초에 1칸
    private static final int MIN_DROP_SPEED = 100; // 최소 드롭 속도
    private static final int BLOCKS_FOR_LEVEL_UP = 25; // 블록 임계값
    private static final int LINES_FOR_LEVEL_UP = 8; // 삭제된 줄 임계값
    private static final int SLOW_DURATION_BLOCKS = 10; // Slow 효과 지속 블록 수
    public static final int DEFAULT_LINES_FOR_ITEM = 10; // 아이템 생성 줄 임계값 기본값
    public static final int MIN_LINES_FOR_ITEM = 1;
    public static final int MAX_LINES_FOR_ITEM = 10;
    private int linesForItem = DEFAULT_LINES_FOR_ITEM;
    public static final int MAX_LEVEL = 10;
    // 디버그 모드에서 직접 지정할 수 있는 하강 속도 범위 (일반 진행 범위보다 넓다)
    public static final int DEBUG_MIN_DROP_SPEED = 50;
    public static final int DEBUG_MAX_DROP_SPEED = 2000;

    // 레벨이 하나 오를 때 하강 간격에 곱하는 비율 (NORMAL 20% 감소 기준, EASY·HARD는 감소폭 ±20%)
    private static double speedRatio(Difficulty difficulty) {
        return switch (difficulty) {
            case EASY -> 0.84;
            case NORMAL -> 0.80;
            case HARD -> 0.76;
        };
    }

    // 레벨·난이도별 하강 간격(ms): 1000 × 비율^(레벨-1), 최소 100ms
    public static int dropSpeedFor(int level, Difficulty difficulty) {
        int clamped = Math.max(1, Math.min(MAX_LEVEL, level));
        long ms = Math.round(INITIAL_DROP_SPEED * Math.pow(speedRatio(difficulty), clamped - 1));
        return (int) Math.max(MIN_DROP_SPEED, ms);
    }

    public int getDropSpeed() {
        if (debugDropSpeed > 0) return debugDropSpeed;
        return dropSpeedFor(currentLevel - slowLevels, difficulty);
    }

    public int getCountBlock() {
        return countBlock;
    }

    public int getCountClearLine() {
        return countClearLine;
    }

    public int getCurrentLevel() {
        return currentLevel;
    }

    public int getTotalLinesCleared(){
        return totalLinesCleared;
    }

    // {(미사용) 0, 최소속도, 레벨업 블록 수, 레벨업 줄 수, 현재속도}
    public int[] getLevelSettings() {
        return new int[] {0, MIN_DROP_SPEED, BLOCKS_FOR_LEVEL_UP, LINES_FOR_LEVEL_UP, getDropSpeed()};
    }

    public Difficulty getDifficulty() {
        return difficulty;
    }

    public void setDifficulty(Difficulty difficulty) {
        this.difficulty = difficulty;
    }

    public boolean isGameOver() {
        return gameOver;
    }

    public void setGameOver(boolean gameOver) {
        this.gameOver = gameOver;
    }

    // 디버그 모드: 레벨을 지정하면 그 레벨의 기본 하강 속도로 맞추고 레벨업 진행도·Slow 효과를 초기화한다.
    public void setDebugLevel(int level) {
        currentLevel = Math.max(1, Math.min(MAX_LEVEL, level));
        debugDropSpeed = 0;
        slowLevels = 0;
        slowBlocksLeft = 0;
        countBlock = 0;
        countClearLine = 0;
    }

    // 디버그 모드: 하강 속도를 직접 지정한다 (ms, 작을수록 빠름). 다음 레벨 지정 전까지 유지된다.
    public void setDebugDropSpeed(int speedMs) {
        debugDropSpeed = Math.max(DEBUG_MIN_DROP_SPEED, Math.min(DEBUG_MAX_DROP_SPEED, speedMs));
    }

    // 디버그 모드: 아이템이 등장하는 누적 삭제 줄 간격을 지정한다.
    public void setDebugLinesForItem(int lines) {
        linesForItem = Math.max(MIN_LINES_FOR_ITEM, Math.min(MAX_LINES_FOR_ITEM, lines));
    }

    public int getLinesForItem() {
        return linesForItem;
    }

    // S 한 칸당 속도를 한 단계 낮추고, 다음 10블록 동안 유지한다. 레벨 자체는 내려가지 않는다.
    public void applySlowItem(int slowLines) {
        if (slowLines <= 0) return;
        slowLevels = Math.min(currentLevel - 1, slowLevels + slowLines);
        slowBlocksLeft = slowLevels > 0 ? SLOW_DURATION_BLOCKS : 0;
    }

    public void updateLevelUp(int linesCleared) {
        countBlock++;
        totalLinesCleared += linesCleared;
        countClearLine += linesCleared;
        tickSlow();
        levelUp();
    }

    private void tickSlow() {
        if (slowBlocksLeft > 0 && --slowBlocksLeft == 0) {
            slowLevels = 0;
        }
    }

    // 이번 줄 삭제로 누적 줄 수가 10줄 단위를 넘었는지 확인
    public boolean shouldSpawnItem(int previousTotalLines) {
        return totalLinesCleared / linesForItem > previousTotalLines / linesForItem;
    }

    // 블록 25개 또는 8줄 중 먼저 도달하면 레벨 업, 두 진행도는 함께 초기화
    private void levelUp() {
        if (countBlock < BLOCKS_FOR_LEVEL_UP && countClearLine < LINES_FOR_LEVEL_UP) {
            return;
        }
        countBlock = 0;
        countClearLine = 0;
        currentLevel = Math.min(MAX_LEVEL, currentLevel + 1);
    }
}
