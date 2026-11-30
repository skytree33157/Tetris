package game;

import blocks.core.BlockFactory;
import board.Board;
import difficulty.Difficulty;
import java.util.ArrayList;
import java.util.List;
import score.ScoreManager;

/** P2P 방장 PC에서 서버가 대신 진행하는 봇 한 명. 실제 상대 없이 AiPlayer로 조작한다. */
public final class BotPlayer implements AutoCloseable {
    private static final BattleController.Player SELF = BattleController.Player.ONE;

    // 봇은 원격 상대에게 보낼 공격과 탈락을 서버가 꺼내 처리하도록 결과 권한을 넘겨둔다.
    private final BattleController battle = new BattleController(false);
    private final ActionController action;
    private final GameStateManager state;
    private final ScoreManager score;
    private final GameLoop loop;
    private final AiPlayer ai;

    public BotPlayer(Difficulty difficulty, GameMode mode) {
        state = new GameStateManager();
        state.setDifficulty(difficulty);
        score = new ScoreManager(difficulty);
        action = new ActionController(new Board(), BlockFactory.createRandomBlock(difficulty), state, score,
                difficulty, mode, ActionController.CLEAR_ANIMATION_MS);
        battle.registerPlayer(SELF, action);
        loop = new GameLoop(action, state, score);
        ai = new AiPlayer(battle, SELF, action);
    }

    public void start() {
        battle.start();
        Thread thread = new Thread(loop, "room-bot-loop");
        thread.setDaemon(true);
        thread.start();
        ai.start();
    }

    public ActionController action() { return action; }
    public GameStateManager state() { return state; }
    public ScoreManager score() { return score; }

    /** 서버가 꺼내 상대에게 전달할 공격 행 목록. 호출할 때마다 새로 받은 공격만 반환한다. */
    public List<List<int[]>> drainAttacks() {
        List<List<int[]>> result = new ArrayList<>();
        for (BattleController.Attack attack : battle.drainOutgoingAttacks()) {
            result.add(attack.rows());
        }
        return result;
    }

    /** 이번 호출에서 봇이 탈락했는지 확인하고, 탈락 보고를 소모한다. */
    public boolean drainGameOver() {
        return !battle.drainOutgoingGameOvers().isEmpty();
    }

    public void receiveAttack(List<int[]> rows) {
        battle.receiveAttack(SELF, rows);
    }

    @Override
    public void close() {
        ai.close();
        battle.close();
    }
}
