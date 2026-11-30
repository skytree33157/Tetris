package network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import game.GameMode;

class RoomReadyCancelTest {

    private RoomServer server;
    private RoomClient host;
    private RoomClient client;
    private RoomClient third;

    private int hostSlot;
    private int clientSlot;

    private final RoomTestListener hostEvents = new RoomTestListener();
    private final RoomTestListener thirdEvents = new RoomTestListener();

    private RoomTestListener clientEvents;

    @BeforeEach
    void setUp() throws Exception {
        server = RoomServer.open(0);

        host = connect("방장", hostEvents);
        hostSlot = await(hostEvents.rosters).mySlot();

        assertEquals(0, hostSlot);
    }

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.close();
        }
        if (host != null) {
            host.close();
        }
        if (client != null) {
            client.close();
        }
        if (third != null) {
            third.close();
        }
    }

    @Test
    void clientCanCancelAndPrepareAgain() throws Exception {
        connectClient();

        client.sendReady();
        assertReadyState(false, true);

        client.sendCancelReady();
        assertReadyState(false, false);

        assertTrue(server.markHostReady(GameMode.NORMAL, 0));
        assertReadyState(true, false);

        // 참가자가 준비를 해제했으므로 방장만 준비해도 시작하지 않는다.
        assertWaitingAfterChat();

        client.sendReady();
        assertReadyState(true, true);

        assertStarted(hostEvents, GameMode.NORMAL);
        assertStarted(clientEvents, GameMode.NORMAL);
    }

    @Test
    void hostCanCancelAndChooseModeAgain() throws Exception {
        connectClient();

        assertTrue(server.markHostReady(GameMode.NORMAL, 0));
        assertReadyState(true, false);

        assertTrue(server.cancelHostReady());
        assertReadyState(false, false);

        client.sendReady();
        assertReadyState(false, true);

        // 방장이 준비를 해제한 뒤에는 참가자만 준비해도 시작하지 않는다.
        assertWaitingAfterChat();

        // 방장이 다시 선택한 모드로 시작해야 한다.
        assertTrue(server.markHostReady(GameMode.ITEM, 0));
        assertReadyState(true, true);

        assertStarted(hostEvents, GameMode.ITEM);
        assertStarted(clientEvents, GameMode.ITEM);
    }

    @Test
    void repeatedCancellationIsIgnoredAndChatStillWorks()
            throws Exception {

        connectClient();

        assertFalse(server.cancelHostReady());

        // 아직 준비하지 않은 참가자의 해제 요청도 안전하게 무시한다.
        client.sendCancelReady();

        client.sendReady();
        assertReadyState(false, true);

        client.sendCancelReady();
        assertReadyState(false, false);

        // 이미 해제한 상태에서 다시 요청한다.
        client.sendCancelReady();

        assertWaitingAfterChat();
        assertFalse(server.cancelHostReady());

        host.sendChat("다시 준비하면 알려 주세요.");

        assertChat(
                clientEvents,
                hostSlot,
                "방장",
                "다시 준비하면 알려 주세요."
        );
    }

    @Test
    void cannotCancelAfterGameStarts() throws Exception {
        connectClient();

        client.sendReady();
        assertReadyState(false, true);

        assertTrue(server.markHostReady(GameMode.NORMAL, 0));
        assertReadyState(true, true);

        assertStarted(hostEvents, GameMode.NORMAL);
        assertStarted(clientEvents, GameMode.NORMAL);

        assertFalse(server.cancelHostReady());

        client.sendCancelReady();

        // 늦은 해제 요청 뒤에도 상태와 채팅을 정상적으로 주고받는다.
        assertGameContinuesAfterLateCancellation();
    }

    @Test
    void startedMatchSurvivesCancellationBeforeClientReadsStart()
            throws Exception {

        CompletableFuture<RoomTestListener.RoundStart> cancellation =
                new CompletableFuture<>();

        RoomTestListener delayedClientEvents = new RoomTestListener() {
            @Override
            public void onRoster(
                    int mySlot,
                    List<RoomMember> members) {

                super.onRoster(mySlot, members);

                if (members.size() != 2
                        || !members.get(0).ready()
                        || !members.get(1).ready()) {
                    return;
                }

                try {
                    // 참가자는 아직 START를 읽지 않은 상태에서,
                    // 방장이 START를 받은 것이 확인될 때까지 기다린다.
                    RoomTestListener.RoundStart started =
                            hostEvents.starts.poll(5, TimeUnit.SECONDS);

                    if (started == null) {
                        throw new IllegalStateException(
                                "방장의 게임 시작을 확인하지 못했습니다."
                        );
                    }

                    client.sendCancelReady();
                    cancellation.complete(started);
                } catch (Exception exception) {
                    if (exception instanceof InterruptedException) {
                        Thread.currentThread().interrupt();
                    }

                    cancellation.completeExceptionally(exception);
                }
            }
        };

        connectClient(delayedClientEvents);

        client.sendReady();
        assertReadyState(false, true);

        assertTrue(server.markHostReady(GameMode.NORMAL, 0));
        assertReadyState(true, true);

        assertEquals(
                new RoomTestListener.RoundStart(GameMode.NORMAL, 0),
                cancellation.get(10, TimeUnit.SECONDS)
        );

        // 방장의 START는 위 콜백에서 확인했다.
        assertStarted(clientEvents, GameMode.NORMAL);

        assertGameContinuesAfterLateCancellation();
    }

    @Test
    void waitsForCancelledPlayerInThreePlayerRoom() throws Exception {
        connectClient();

        third = connect("추가 참가자", thirdEvents);
        RoomTestListener.Roster roster = await(thirdEvents.rosters);

        assertEquals(2, roster.mySlot());
        assertEquals(3, roster.members().size());
        assertReadyState(false, false, false);

        assertTrue(server.markHostReady(GameMode.NORMAL, 0));
        assertReadyState(true, false, false);

        client.sendReady();
        assertReadyState(true, true, false);

        client.sendCancelReady();
        assertReadyState(true, false, false);

        third.sendReady();
        assertReadyState(true, false, true);

        // 같은 연결에서 준비 요청 다음에 보낸 채팅까지 수신하여,
        // 서버가 준비 요청 처리를 끝냈는지 확인한다.
        third.sendChat("준비 완료했어요.");

        assertChat(
                clientEvents,
                roster.mySlot(),
                "추가 참가자",
                "준비 완료했어요."
        );
        assertChat(
                hostEvents,
                roster.mySlot(),
                "추가 참가자",
                "준비 완료했어요."
        );

        assertTrue(hostEvents.starts.isEmpty());
        assertTrue(clientEvents.starts.isEmpty());
        assertTrue(thirdEvents.starts.isEmpty());

        // 준비를 해제했던 참가자가 다시 준비해야 시작한다.
        client.sendReady();
        assertReadyState(true, true, true);

        assertStarted(hostEvents, GameMode.NORMAL);
        assertStarted(clientEvents, GameMode.NORMAL);
        assertStarted(thirdEvents, GameMode.NORMAL);
    }

    @Test
    void hostCanAddBotBeforeStartAndBotIsReadyAfterStart() throws Exception {
        assertTrue(server.addBot());

        RoomTestListener.Roster roster = await(hostEvents.rosters);
        assertEquals(2, roster.members().size());
        assertTrue(roster.members().get(1).ready());

        assertTrue(server.markHostReady(GameMode.NORMAL, 0));
        assertStarted(hostEvents, GameMode.NORMAL);

        // 게임이 시작된 뒤에는 봇을 추가할 수 없다.
        assertFalse(server.addBot());
    }

    @Test
    void battleEndsWhenOnlyBotsRemainAndBotRanksFirst() throws Exception {
        connectClient();
        assertTrue(server.addBot());
        assertTrue(server.markHostReady(GameMode.NORMAL, 0));
        client.sendReady();
        assertStarted(hostEvents, GameMode.NORMAL);

        // 사람 참가자가 모두 탈락하면 살아남은 봇이 1등이 되고 게임이 끝난다.
        client.sendOut();
        assertEquals(clientSlot, (int) await(hostEvents.outSlots));
        host.sendOut();

        assertEquals(List.of(2, 0, 1), await(hostEvents.rankings));
        assertEquals(List.of(2, 0, 1), await(clientEvents.rankings));
    }

    private void connectClient() throws Exception {
        connectClient(new RoomTestListener());
    }

    private void connectClient(RoomTestListener listener)
            throws Exception {

        clientEvents = listener;
        client = connect("참가자", clientEvents);

        RoomTestListener.Roster roster = await(clientEvents.rosters);
        clientSlot = roster.mySlot();

        assertEquals(1, clientSlot);
        assertEquals(2, roster.members().size());
    }

    private RoomClient connect(
            String name,
            RoomTestListener listener) throws IOException {

        return RoomClient.connect(
                "127.0.0.1",
                server.getPort(),
                name,
                listener
        );
    }

    // 참가자에게 도착한 목록으로 각 자리의 준비 상태를 확인한다.
    private void assertReadyState(boolean... expected)
            throws InterruptedException {

        RoomTestListener.Roster roster = await(clientEvents.rosters);

        assertEquals(expected.length, roster.members().size());

        for (int i = 0; i < expected.length; i++) {
            assertEquals(
                    expected[i],
                    roster.members().get(i).ready(),
                    i + "번 슬롯의 준비 상태가 다릅니다."
            );
        }
    }

    private void assertWaitingAfterChat() throws Exception {
        client.sendChat("아직 대기 중이에요.");

        assertChat(
                hostEvents,
                clientSlot,
                "참가자",
                "아직 대기 중이에요."
        );

        assertTrue(hostEvents.starts.isEmpty());
        assertTrue(clientEvents.starts.isEmpty());
    }

    private void assertGameContinuesAfterLateCancellation()
            throws Exception {

        client.sendStatus(new GameStatus(17, 1, 0, false));

        RoomTestListener.StatusMessage received =
                await(hostEvents.statuses);

        assertEquals(clientSlot, received.slot());
        assertEquals(17, received.status().getScore());
        assertFalse(received.status().isGameOver());

        host.sendChat("게임이 계속 진행 중이에요.");

        assertChat(
                clientEvents,
                hostSlot,
                "방장",
                "게임이 계속 진행 중이에요."
        );

        // 시작 후 해제가 무시되었다면 준비 상태 변경도 오지 않는다.
        assertTrue(clientEvents.rosters.isEmpty());
    }

    private static void assertChat(
            RoomTestListener listener,
            int senderSlot,
            String senderName,
            String message) throws InterruptedException {

        assertEquals(
                new RoomTestListener.ChatMessage(
                        senderSlot,
                        senderName,
                        message
                ),
                await(listener.chats)
        );
    }

    private static void assertStarted(
            RoomTestListener listener,
            GameMode mode) throws InterruptedException {

        assertEquals(
                new RoomTestListener.RoundStart(mode, 0),
                await(listener.starts)
        );
    }

    private static <T> T await(BlockingQueue<T> events)
            throws InterruptedException {

        T event = events.poll(5, TimeUnit.SECONDS);
        assertNotNull(event, "5초 안에 통신 결과를 받지 못했습니다.");
        return event;
    }
}