package network;

import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;

import game.GameMode;

// Room 통신 테스트에서 받은 이벤트를 기록하는 공용 도우미
public class RoomTestListener implements RoomClient.Listener {

    public record ChatMessage(
            int senderSlot,
            String senderName,
            String message) {
    }

    public record Roster(
            int mySlot,
            List<RoomMember> members) {
    }

    public record RoundStart(
            GameMode mode,
            int timeLimitSeconds) {
    }

    public record StatusMessage(
            int slot,
            GameStatus status) {
    }

    public final BlockingQueue<ChatMessage> chats =
            new LinkedBlockingQueue<>();

    public final BlockingQueue<Roster> rosters =
            new LinkedBlockingQueue<>();

    public final BlockingQueue<RoundStart> starts =
            new LinkedBlockingQueue<>();

    public final BlockingQueue<StatusMessage> statuses =
            new LinkedBlockingQueue<>();

    public final BlockingQueue<Integer> outSlots =
            new LinkedBlockingQueue<>();

    public final BlockingQueue<List<Integer>> rankings =
            new LinkedBlockingQueue<>();

    public final BlockingQueue<String> errors =
            new LinkedBlockingQueue<>();

    public final CountDownLatch disconnected =
            new CountDownLatch(1);

    @Override
    public void onRoster(int mySlot, List<RoomMember> members) {
        rosters.offer(new Roster(mySlot, List.copyOf(members)));
    }

    @Override
    public void onChat(
            int senderSlot,
            String senderName,
            String message) {

        chats.offer(new ChatMessage(
                senderSlot,
                senderName,
                message
        ));
    }

    @Override
    public void onStart(GameMode mode, int timeLimitSeconds) {
        starts.offer(new RoundStart(mode, timeLimitSeconds));
    }

    @Override
    public void onStatus(int slot, GameStatus status) {
        statuses.offer(new StatusMessage(slot, status));
    }

    @Override
    public void onAttack(List<int[]> rows) {
        // 채팅·준비 상태 테스트에서는 사용하지 않는다.
    }

    @Override
    public void onPlayerOut(int slot) {
        outSlots.offer(slot);
    }

    @Override
    public void onAttackTarget(int slot) {
        // 공격 대상 선택은 별도 기능에서 검증한다.
    }

    @Override
    public void onRoomEnd(List<Integer> rankingSlots) {
        rankings.offer(List.copyOf(rankingSlots));
    }

    @Override
    public void onError(String message) {
        errors.offer(message);
    }

    @Override
    public void onDisconnected() {
        disconnected.countDown();
    }
}