package network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import game.GameMode;

class RoomChatTest {

    private static final String HOST_NAME = "방장";
    private static final String CLIENT_NAME = "참가자";
    private static final String THIRD_NAME = "추가 참가자";

    private RoomServer server;
    private RoomClient host;
    private RoomClient client;
    private RoomClient third;

    private int hostSlot;
    private int clientSlot;

    private final RoomTestListener hostEvents = new RoomTestListener();
    private final RoomTestListener clientEvents = new RoomTestListener();
    private final RoomTestListener thirdEvents = new RoomTestListener();

    @BeforeEach
    void setUp() throws Exception {
        // 0을 지정하면 운영체제가 사용 가능한 포트를 배정한다.
        server = RoomServer.open(0);

        // 방장이 먼저 입장하도록 참가자 목록 수신까지 기다린다.
        host = connect(HOST_NAME, hostEvents);
        hostSlot = await(hostEvents.rosters).mySlot();

        client = connect(CLIENT_NAME, clientEvents);
        RoomTestListener.Roster roster = await(clientEvents.rosters);
        clientSlot = roster.mySlot();

        assertEquals(0, hostSlot);
        assertEquals(1, clientSlot);
        assertEquals(2, roster.members().size());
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
    void exchangesKoreanChatInBothDirections() throws Exception {
        host.sendChat("안녕하세요! 같이 게임해요.");
        assertChat(
                clientEvents,
                hostSlot,
                HOST_NAME,
                "안녕하세요! 같이 게임해요."
        );

        client.sendChat("좋아요! 준비됐어요.");
        assertChat(
                hostEvents,
                clientSlot,
                CLIENT_NAME,
                "좋아요! 준비됐어요."
        );
    }

    @Test
    void sendsMessageAtMaximumLength() throws Exception {
        String message = "가".repeat(RoomProtocol.MAX_CHAT_LENGTH);

        host.sendChat(message);

        assertChat(clientEvents, hostSlot, HOST_NAME, message);
    }

    @Test
    void rejectsInvalidMessagesWithoutBreakingConnection() throws Exception {
        assertThrows(
                NullPointerException.class,
                () -> host.sendChat(null)
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> host.sendChat("")
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> host.sendChat(" \t\n ")
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> host.sendChat(
                        "가".repeat(RoomProtocol.MAX_CHAT_LENGTH + 1)
                )
        );

        // 잘못된 입력을 거부한 뒤에도 양방향 통신이 가능해야 한다.
        host.sendChat("정상 메시지");
        assertChat(clientEvents, hostSlot, HOST_NAME, "정상 메시지");

        client.sendChat("응답 메시지");
        assertChat(hostEvents, clientSlot, CLIENT_NAME, "응답 메시지");
    }

    @Test
    void allowsChatWhenOnlyOnePlayerIsReady() throws Exception {
        client.sendReady();

        RoomTestListener.Roster roster = await(clientEvents.rosters);

        assertTrue(roster.members().get(clientSlot).ready());
        assertFalse(roster.members().get(hostSlot).ready());

        client.sendChat("준비하고 기다리는 중이에요.");
        assertChat(
                hostEvents,
                clientSlot,
                CLIENT_NAME,
                "준비하고 기다리는 중이에요."
        );

        host.sendChat("잠시만 기다려 주세요.");
        assertChat(
                clientEvents,
                hostSlot,
                HOST_NAME,
                "잠시만 기다려 주세요."
        );

        assertTrue(hostEvents.starts.isEmpty());
        assertTrue(clientEvents.starts.isEmpty());
    }

    @Test
    void exchangesChatAfterGameStarts() throws Exception {
        assertTrue(server.startGame(GameMode.ITEM, 0));

        assertStarted(hostEvents, GameMode.ITEM);
        assertStarted(clientEvents, GameMode.ITEM);

        host.sendChat("게임 중에도 채팅!");
        assertChat(
                clientEvents,
                hostSlot,
                HOST_NAME,
                "게임 중에도 채팅!"
        );

        client.sendChat("잘 보여요.");
        assertChat(
                hostEvents,
                clientSlot,
                CLIENT_NAME,
                "잘 보여요."
        );
    }

    @Test
    void rejectsChatAfterConnectionCloses() {
        host.close();

        assertThrows(
                IOException.class,
                () -> host.sendChat("연결 종료 후 메시지")
        );
    }

    @Test
    void broadcastsToOtherParticipantsWithoutEchoingToSender()
            throws Exception {

        third = connect(THIRD_NAME, thirdEvents);
        RoomTestListener.Roster roster = await(thirdEvents.rosters);

        assertEquals(3, roster.members().size());

        host.sendChat("모두에게 보내는 메시지");

        assertChat(
                clientEvents,
                hostSlot,
                HOST_NAME,
                "모두에게 보내는 메시지"
        );
        assertChat(
                thirdEvents,
                hostSlot,
                HOST_NAME,
                "모두에게 보내는 메시지"
        );

        client.sendChat("잘 받았어요.");

        // 방장에게 자기 메시지가 되돌아왔다면 이 검증에서 실패한다.
        assertChat(
                hostEvents,
                clientSlot,
                CLIENT_NAME,
                "잘 받았어요."
        );
        assertChat(
                thirdEvents,
                clientSlot,
                CLIENT_NAME,
                "잘 받았어요."
        );
    }

    @Test
    void eliminatedPlayerCanChatWhileOthersKeepPlaying()
            throws Exception {

        third = connect(THIRD_NAME, thirdEvents);
        await(thirdEvents.rosters);

        assertTrue(server.startGame(GameMode.NORMAL, 0));

        assertStarted(hostEvents, GameMode.NORMAL);
        assertStarted(clientEvents, GameMode.NORMAL);
        assertStarted(thirdEvents, GameMode.NORMAL);

        host.sendOut();

        int eliminatedSlot = await(clientEvents.outSlots);
        assertEquals(hostSlot, eliminatedSlot);

        // 세 명 중 한 명만 탈락했으므로 게임은 계속 진행된다.
        host.sendChat("저는 탈락했지만 응원할게요!");

        assertChat(
                clientEvents,
                hostSlot,
                HOST_NAME,
                "저는 탈락했지만 응원할게요!"
        );
        assertChat(
                thirdEvents,
                hostSlot,
                HOST_NAME,
                "저는 탈락했지만 응원할게요!"
        );

        assertTrue(clientEvents.rankings.isEmpty());
    }

    @Test
    void handlesChatAndGameStatusOnSameConnection() throws Exception {
        assertTrue(server.startGame(GameMode.NORMAL, 0));

        assertStarted(hostEvents, GameMode.NORMAL);
        assertStarted(clientEvents, GameMode.NORMAL);

        host.sendChat("상태 전송 전");
        host.sendStatus(new GameStatus(1200, 2, 3, false));
        host.sendChat("상태 전송 후");

        assertChat(
                clientEvents,
                hostSlot,
                HOST_NAME,
                "상태 전송 전"
        );

        RoomTestListener.StatusMessage received =
                await(clientEvents.statuses);

        assertEquals(hostSlot, received.slot());
        assertEquals(1200, received.status().getScore());
        assertEquals(2, received.status().getLevel());
        assertEquals(3, received.status().getLines());
        assertFalse(received.status().isGameOver());

        assertChat(
                clientEvents,
                hostSlot,
                HOST_NAME,
                "상태 전송 후"
        );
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

    // 다른 스레드에서 전달하는 통신 결과를 최대 5초까지 기다린다.
    private static <T> T await(BlockingQueue<T> events)
            throws InterruptedException {

        T event = events.poll(5, TimeUnit.SECONDS);
        assertNotNull(event, "5초 안에 통신 결과를 받지 못했습니다.");
        return event;
    }
}